package com.denmentor.dto.subscription;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class SubscriptionDtos {

    @Data
    @Builder
    public static class PlanResponse {
        private UUID id;
        private String code;
        private String name;
        private String tagline;
        private String description;
        private BigDecimal monthlyPriceInr;
        private BigDecimal yearlyPriceInr;
        private int maxBranches;
        private int maxStaffPerBranch;
        private boolean patientMobileAppEnabled;
        private boolean doctorPatientChatEnabled;
        private boolean xrayDocumentVaultEnabled;
        private boolean followupRemindersEnabled;
        private boolean staffPermissionsEnabled;
        private boolean prioritySupportEnabled;
        private List<String> features;
        private boolean popular;
        private boolean active;
        private int sortOrder;
    }

    @Data
    public static class CreateCheckoutOrderRequest {
        @NotNull(message = "Plan ID is required")
        private UUID planId;

        @NotBlank(message = "Billing cycle is required (MONTHLY or YEARLY)")
        private String billingCycle;
    }

    @Data
    @Builder
    public static class CheckoutOrderResponse {
        private UUID paymentId;
        private String razorpayOrderId;
        private String razorpayKeyId;
        private long amountPaise;
        private BigDecimal amountInr;
        private String currency;
        private String planName;
        private String billingCycle;
        private boolean testMode;
        private String testPaymentIdHint;
        private String testSignatureHint;
    }

    @Data
    public static class VerifyPaymentRequest {
        @NotBlank(message = "Razorpay order ID is required")
        private String razorpayOrderId;

        @NotBlank(message = "Razorpay payment ID is required")
        private String razorpayPaymentId;

        @NotBlank(message = "Razorpay signature is required")
        private String razorpaySignature;
    }

    @Data
    @Builder
    public static class SubscriptionSummaryResponse {
        private UUID id;
        private UUID planId;
        private String planCode;
        private String planName;
        private String billingCycle;
        private String status;
        private Instant startDate;
        private Instant expiryDate;
        private boolean autoRenew;
        private int maxBranches;
        private int maxStaffPerBranch;
        private boolean doctorPatientChatEnabled;
        private boolean xrayDocumentVaultEnabled;
        private boolean followupRemindersEnabled;
        private boolean staffPermissionsEnabled;
    }

    @Data
    @Builder
    public static class PaymentResponse {
        private UUID id;
        private UUID organizationId;
        private String organizationName;
        private String planName;
        private String billingCycle;
        private BigDecimal amountInr;
        private String currency;
        private String razorpayOrderId;
        private String razorpayPaymentId;
        private String status;
        private Instant paidAt;
        private Instant createdAt;
    }

    @Data
    @Builder
    public static class InvoiceResponse {
        private UUID id;
        private String invoiceNumber;
        private String billingName;
        private String billingEmail;
        private String planName;
        private String billingCycle;
        private BigDecimal subtotalInr;
        private BigDecimal taxInr;
        private BigDecimal totalInr;
        private Instant issuedAt;
        private Instant periodStart;
        private Instant periodEnd;
    }
}

