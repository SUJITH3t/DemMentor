package com.denmentor.controller;

import com.denmentor.common.ApiResponse;
import com.denmentor.dto.subscription.SubscriptionDtos;
import com.denmentor.service.SubscriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @GetMapping("/current")
    public ResponseEntity<ApiResponse<SubscriptionDtos.SubscriptionSummaryResponse>> getCurrentSubscription() {
        return ResponseEntity.ok(ApiResponse.ok(subscriptionService.getCurrentSubscription()));
    }

    @PostMapping("/checkout/order")
    public ResponseEntity<ApiResponse<SubscriptionDtos.CheckoutOrderResponse>> createCheckoutOrder(
            @Valid @RequestBody SubscriptionDtos.CreateCheckoutOrderRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Checkout order created", subscriptionService.createCheckoutOrder(request)));
    }

    @PostMapping("/checkout/verify")
    public ResponseEntity<ApiResponse<SubscriptionDtos.SubscriptionSummaryResponse>> verifyPayment(
            @Valid @RequestBody SubscriptionDtos.VerifyPaymentRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Payment verified and subscription activated",
                subscriptionService.verifyAndActivatePayment(request)));
    }

    @PostMapping("/auto-renew")
    public ResponseEntity<ApiResponse<SubscriptionDtos.SubscriptionSummaryResponse>> toggleAutoRenew(
            @RequestParam boolean enabled
    ) {
        return ResponseEntity.ok(ApiResponse.ok(subscriptionService.toggleAutoRenew(enabled)));
    }

    @GetMapping("/payments")
    public ResponseEntity<ApiResponse<List<SubscriptionDtos.PaymentResponse>>> getPayments() {
        return ResponseEntity.ok(ApiResponse.ok(subscriptionService.getPaymentHistory()));
    }

    @GetMapping("/invoices")
    public ResponseEntity<ApiResponse<List<SubscriptionDtos.InvoiceResponse>>> getInvoices() {
        return ResponseEntity.ok(ApiResponse.ok(subscriptionService.getInvoices()));
    }

    @GetMapping("/invoices/{invoiceId}/pdf")
    public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable UUID invoiceId) {
        byte[] pdf = subscriptionService.downloadInvoicePdf(invoiceId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"invoice-" + invoiceId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}

