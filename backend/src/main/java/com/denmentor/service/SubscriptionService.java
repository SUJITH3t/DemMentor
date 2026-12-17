package com.denmentor.service;

import com.denmentor.dto.subscription.SubscriptionDtos;
import com.denmentor.entity.Invoice;
import com.denmentor.entity.Organization;
import com.denmentor.entity.Payment;
import com.denmentor.entity.PlatformSetting;
import com.denmentor.entity.Subscription;
import com.denmentor.entity.SubscriptionPlan;
import com.denmentor.exception.ApiException;
import com.denmentor.exception.ForbiddenException;
import com.denmentor.exception.ResourceNotFoundException;
import com.denmentor.repository.InvoiceRepository;
import com.denmentor.repository.PaymentRepository;
import com.denmentor.repository.PlatformSettingRepository;
import com.denmentor.repository.SubscriptionPlanRepository;
import com.denmentor.repository.SubscriptionRepository;
import com.denmentor.security.TenantAccessService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private final TenantAccessService tenantAccessService;
    private final SubscriptionPlanRepository planRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final PlatformSettingRepository platformSettingRepository;
    private final RazorpayGatewayService razorpayGatewayService;
    private final PdfGenerationService pdfGenerationService;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public SubscriptionDtos.SubscriptionSummaryResponse getCurrentSubscription() {
        Organization org = tenantAccessService.requireCurrentOrganization();
        Subscription sub = subscriptionRepository.findFirstByOrganization_IdOrderByCreatedAtDesc(org.getId())
                .orElse(null);
        if (sub == null) {
            return null;
        }
        String effectiveStatus = sub.getStatus();
        if ("ACTIVE".equals(effectiveStatus) && sub.getExpiryDate() != null && sub.getExpiryDate().isBefore(Instant.now())) {
            effectiveStatus = "EXPIRED";
        }
        return toSummaryResponse(sub, effectiveStatus);
    }

    @Transactional
    public SubscriptionDtos.CheckoutOrderResponse createCheckoutOrder(SubscriptionDtos.CreateCheckoutOrderRequest req) {
        tenantAccessService.requireDoctorOwner();
        Organization org = tenantAccessService.requireCurrentOrganization();

        SubscriptionPlan plan = planRepository.findById(req.getPlanId())
                .filter(SubscriptionPlan::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription plan not found or inactive"));

        String cycle = req.getBillingCycle().trim().toUpperCase();
        if (!"MONTHLY".equals(cycle) && !"YEARLY".equals(cycle)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Billing cycle must be MONTHLY or YEARLY");
        }

        BigDecimal baseAmount = "YEARLY".equals(cycle) ? plan.getYearlyPriceInr() : plan.getMonthlyPriceInr();
        BigDecimal gstRate = getGstRate();
        BigDecimal taxAmount = baseAmount.multiply(gstRate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = baseAmount.add(taxAmount);

        String receipt = "dm_" + org.getClinicCode() + "_" + System.currentTimeMillis();
        RazorpayGatewayService.CreatedOrder order = razorpayGatewayService.createOrder(totalAmount, receipt);

        Payment payment = new Payment();
        payment.setOrganization(org);
        payment.setPlan(plan);
        payment.setBillingCycle(cycle);
        payment.setAmountInr(totalAmount);
        payment.setCurrency("INR");
        payment.setGateway("RAZORPAY");
        payment.setRazorpayOrderId(order.orderId());
        payment.setStatus("CREATED");
        payment = paymentRepository.save(payment);

        auditLogService.log(org.getId(), null, "PAYMENT_ORDER_CREATED", "PAYMENT",
                payment.getId().toString(), "Created Razorpay order for " + plan.getName() + " (" + cycle + ")");

        String testPaymentIdHint = null;
        String testSigHint = null;
        if (order.testMode() && order.testSignatureHint() != null) {
            String[] parts = order.testSignatureHint().split(":", 2);
            testPaymentIdHint = parts[0];
            testSigHint = parts[1];
        }

        return SubscriptionDtos.CheckoutOrderResponse.builder()
                .paymentId(payment.getId())
                .razorpayOrderId(order.orderId())
                .razorpayKeyId(order.keyId())
                .amountPaise(order.amountPaise())
                .amountInr(totalAmount)
                .currency(order.currency())
                .planName(plan.getName())
                .billingCycle(cycle)
                .testMode(order.testMode())
                .testPaymentIdHint(testPaymentIdHint)
                .testSignatureHint(testSigHint)
                .build();
    }

    @Transactional
    public SubscriptionDtos.SubscriptionSummaryResponse verifyAndActivatePayment(SubscriptionDtos.VerifyPaymentRequest req) {
        tenantAccessService.requireDoctorOwner();
        Organization org = tenantAccessService.requireCurrentOrganization();

        Payment payment = paymentRepository.findByRazorpayOrderId(req.getRazorpayOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment order not found"));

        if (!payment.getOrganization().getId().equals(org.getId())) {
            throw new ForbiddenException("Payment order does not belong to your organization");
        }

        if ("VERIFIED".equals(payment.getStatus()) && payment.getSubscription() != null) {
            return toSummaryResponse(payment.getSubscription(), payment.getSubscription().getStatus());
        }

        boolean validSig = razorpayGatewayService.verifyPaymentSignature(
                req.getRazorpayOrderId(),
                req.getRazorpayPaymentId(),
                req.getRazorpaySignature()
        );

        if (!validSig) {
            payment.setStatus("FAILED");
            payment.setFailureReason("Invalid Razorpay HMAC signature");
            paymentRepository.save(payment);
            auditLogService.log(org.getId(), null, "PAYMENT_VERIFICATION_FAILED", "PAYMENT",
                    payment.getId().toString(), "Invalid Razorpay signature for order " + req.getRazorpayOrderId());
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payment signature verification failed");
        }

        Subscription activated = activateSubscriptionForPayment(payment, req.getRazorpayPaymentId(), req.getRazorpaySignature());
        return toSummaryResponse(activated, activated.getStatus());
    }

    @Transactional
    public void processWebhook(String rawPayload, String webhookSignature) {
        if (!razorpayGatewayService.verifyWebhookSignature(rawPayload, webhookSignature)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid Razorpay webhook signature");
        }
        try {
            JsonNode root = objectMapper.readTree(rawPayload);
            String event = root.path("event").asText("");
            JsonNode entity = root.path("payload").path("payment").path("entity");
            String orderId = entity.path("order_id").asText(null);
            String paymentId = entity.path("id").asText(null);
            if (orderId == null) {
                return;
            }
            Payment payment = paymentRepository.findByRazorpayOrderId(orderId).orElse(null);
            if (payment == null) {
                return;
            }
            if ("payment.captured".equals(event) || "order.paid".equals(event)) {
                if (!"VERIFIED".equals(payment.getStatus())) {
                    activateSubscriptionForPayment(payment, paymentId, "webhook-verified");
                }
            } else if ("payment.failed".equals(event)) {
                payment.setStatus("FAILED");
                payment.setFailureReason(entity.path("error_description").asText("Payment failed at gateway"));
                paymentRepository.save(payment);
            }
        } catch (Exception ex) {
            log.error("Failed processing Razorpay webhook", ex);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid webhook payload");
        }
    }

    @Transactional
    public SubscriptionDtos.SubscriptionSummaryResponse toggleAutoRenew(boolean autoRenew) {
        tenantAccessService.requireDoctorOwner();
        Organization org = tenantAccessService.requireCurrentOrganization();
        Subscription sub = subscriptionRepository.findFirstByOrganization_IdAndStatusOrderByExpiryDateDesc(org.getId(), "ACTIVE")
                .orElseThrow(() -> new ResourceNotFoundException("No active subscription found"));
        sub.setAutoRenew(autoRenew);
        if (!autoRenew) {
            sub.setCancelledAt(Instant.now());
        } else {
            sub.setCancelledAt(null);
        }
        sub = subscriptionRepository.save(sub);
        auditLogService.log(org.getId(), null, "SUBSCRIPTION_AUTORENEW_UPDATED", "SUBSCRIPTION",
                sub.getId().toString(), "autoRenew=" + autoRenew);
        return toSummaryResponse(sub, sub.getStatus());
    }

    @Transactional(readOnly = true)
    public List<SubscriptionDtos.PaymentResponse> getPaymentHistory() {
        Organization org = tenantAccessService.requireCurrentOrganization();
        return paymentRepository.findAllByOrganization_IdOrderByCreatedAtDesc(org.getId()).stream()
                .map(p -> SubscriptionDtos.PaymentResponse.builder()
                        .id(p.getId())
                        .organizationId(org.getId())
                        .organizationName(org.getName())
                        .planName(p.getPlan().getName())
                        .billingCycle(p.getBillingCycle())
                        .amountInr(p.getAmountInr())
                        .currency(p.getCurrency())
                        .razorpayOrderId(p.getRazorpayOrderId())
                        .razorpayPaymentId(p.getRazorpayPaymentId())
                        .status(p.getStatus())
                        .paidAt(p.getPaidAt())
                        .createdAt(p.getCreatedAt())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SubscriptionDtos.InvoiceResponse> getInvoices() {
        Organization org = tenantAccessService.requireCurrentOrganization();
        return invoiceRepository.findAllByOrganization_IdOrderByIssuedAtDesc(org.getId()).stream()
                .map(inv -> SubscriptionDtos.InvoiceResponse.builder()
                        .id(inv.getId())
                        .invoiceNumber(inv.getInvoiceNumber())
                        .billingName(inv.getBillingName())
                        .billingEmail(inv.getBillingEmail())
                        .planName(inv.getPlanName())
                        .billingCycle(inv.getBillingCycle())
                        .subtotalInr(inv.getSubtotalInr())
                        .taxInr(inv.getTaxInr())
                        .totalInr(inv.getTotalInr())
                        .issuedAt(inv.getIssuedAt())
                        .periodStart(inv.getPeriodStart())
                        .periodEnd(inv.getPeriodEnd())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public byte[] downloadInvoicePdf(UUID invoiceId) {
        Organization org = tenantAccessService.requireCurrentOrganization();
        Invoice invoice = invoiceRepository.findByIdAndOrganization_Id(invoiceId, org.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        return pdfGenerationService.generateInvoicePdf(invoice);
    }

    private Subscription activateSubscriptionForPayment(Payment payment, String paymentId, String signature) {
        Organization org = payment.getOrganization();
        SubscriptionPlan plan = payment.getPlan();

        // Mark any prior active subscriptions as cancelled/superseded when upgrading/renewing
        subscriptionRepository.findFirstByOrganization_IdAndStatusOrderByExpiryDateDesc(org.getId(), "ACTIVE")
                .ifPresent(prev -> {
                    prev.setStatus("CANCELLED");
                    prev.setCancelledAt(Instant.now());
                    subscriptionRepository.save(prev);
                });

        Instant now = Instant.now();
        long days = "YEARLY".equals(payment.getBillingCycle()) ? 365L : 30L;
        Instant expiry = now.plus(days, ChronoUnit.DAYS);

        Subscription sub = new Subscription();
        sub.setOrganization(org);
        sub.setPlan(plan);
        sub.setBillingCycle(payment.getBillingCycle());
        sub.setStatus("ACTIVE");
        sub.setStartDate(now);
        sub.setExpiryDate(expiry);
        sub.setAutoRenew(true);
        sub = subscriptionRepository.save(sub);

        payment.setSubscription(sub);
        payment.setRazorpayPaymentId(paymentId);
        payment.setRazorpaySignature(signature);
        payment.setStatus("VERIFIED");
        payment.setPaidAt(now);
        paymentRepository.save(payment);

        BigDecimal baseAmount = "YEARLY".equals(payment.getBillingCycle())
                ? plan.getYearlyPriceInr() : plan.getMonthlyPriceInr();
        BigDecimal tax = payment.getAmountInr().subtract(baseAmount);

        Invoice invoice = new Invoice();
        invoice.setOrganization(org);
        invoice.setSubscription(sub);
        invoice.setPayment(payment);
        invoice.setInvoiceNumber("INV-DM-" + System.currentTimeMillis());
        invoice.setBillingName(org.getName());
        invoice.setBillingEmail(org.getEmail() != null ? org.getEmail() : org.getOwnerUser().getEmail());
        invoice.setBillingAddress(org.getAddress());
        invoice.setPlanName(plan.getName());
        invoice.setBillingCycle(payment.getBillingCycle());
        invoice.setSubtotalInr(baseAmount);
        invoice.setTaxInr(tax.max(BigDecimal.ZERO));
        invoice.setTotalInr(payment.getAmountInr());
        invoice.setIssuedAt(now);
        invoice.setPeriodStart(now);
        invoice.setPeriodEnd(expiry);
        invoiceRepository.save(invoice);

        auditLogService.log(org.getId(), null, "SUBSCRIPTION_ACTIVATED", "SUBSCRIPTION",
                sub.getId().toString(), "Activated " + plan.getName() + " (" + payment.getBillingCycle() + ")");

        return sub;
    }

    private BigDecimal getGstRate() {
        return platformSettingRepository.findById("GST_PERCENTAGE")
                .map(PlatformSetting::getSettingValue)
                .map(val -> {
                    try {
                        return new BigDecimal(val);
                    } catch (NumberFormatException ex) {
                        return BigDecimal.valueOf(18);
                    }
                })
                .orElse(BigDecimal.valueOf(18));
    }

    private SubscriptionDtos.SubscriptionSummaryResponse toSummaryResponse(Subscription sub, String effectiveStatus) {
        SubscriptionPlan plan = sub.getPlan();
        return SubscriptionDtos.SubscriptionSummaryResponse.builder()
                .id(sub.getId())
                .planId(plan.getId())
                .planCode(plan.getCode())
                .planName(plan.getName())
                .billingCycle(sub.getBillingCycle())
                .status(effectiveStatus)
                .startDate(sub.getStartDate())
                .expiryDate(sub.getExpiryDate())
                .autoRenew(sub.isAutoRenew())
                .maxBranches(plan.getMaxBranches())
                .maxStaffPerBranch(plan.getMaxStaffPerBranch())
                .doctorPatientChatEnabled(plan.isDoctorPatientChatEnabled())
                .xrayDocumentVaultEnabled(plan.isXrayDocumentVaultEnabled())
                .followupRemindersEnabled(plan.isFollowupRemindersEnabled())
                .staffPermissionsEnabled(plan.isStaffPermissionsEnabled())
                .build();
    }
}

