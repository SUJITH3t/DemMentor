package com.denmentor.service;

import com.denmentor.config.AppProperties;
import com.denmentor.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RazorpayGatewayService {

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public record CreatedOrder(String orderId, long amountPaise, String currency, String keyId, boolean testMode, String testSignatureHint) {}

    public CreatedOrder createOrder(BigDecimal amountInr, String receipt) {
        long amountPaise = amountInr.multiply(BigDecimal.valueOf(100)).longValueExact();
        if (!appProperties.getRazorpay().isLiveConfigured()) {
            String devOrderId = "order_dev_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
            String devPaymentIdPreview = "pay_dev_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
            String sig = computeHmacSha256(devOrderId + "|" + devPaymentIdPreview, getEffectiveSecret());
            log.info("Razorpay live credentials not configured; created signed dev-mode order {}", devOrderId);
            return new CreatedOrder(devOrderId, amountPaise, "INR", "rzp_test_dev_mode", true, devPaymentIdPreview + ":" + sig);
        }

        try {
            String auth = Base64.getEncoder().encodeToString(
                    (appProperties.getRazorpay().getKeyId() + ":" + appProperties.getRazorpay().getKeySecret())
                            .getBytes(StandardCharsets.UTF_8));
            String body = objectMapper.writeValueAsString(Map.of(
                    "amount", amountPaise,
                    "currency", "INR",
                    "receipt", receipt
            ));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.razorpay.com/v1/orders"))
                    .header("Authorization", "Basic " + auth)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("Razorpay order creation failed: status={} body={}", response.statusCode(), response.body());
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Unable to create Razorpay payment order");
            }
            JsonNode json = objectMapper.readTree(response.body());
            return new CreatedOrder(
                    json.get("id").asText(),
                    amountPaise,
                    "INR",
                    appProperties.getRazorpay().getKeyId(),
                    false,
                    null
            );
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Failed communicating with Razorpay: " + ex.getMessage());
        }
    }

    public boolean verifyPaymentSignature(String orderId, String paymentId, String signature) {
        if (orderId == null || paymentId == null || signature == null) {
            return false;
        }
        String expected = computeHmacSha256(orderId + "|" + paymentId, getEffectiveSecret());
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8));
    }

    public boolean verifyWebhookSignature(String payload, String signature) {
        String webhookSecret = appProperties.getRazorpay().getWebhookSecret();
        if (webhookSecret == null || webhookSecret.isBlank()) {
            webhookSecret = getEffectiveSecret();
        }
        if (payload == null || signature == null) {
            return false;
        }
        String expected = computeHmacSha256(payload, webhookSecret);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8));
    }

    public String computeTestSignature(String orderId, String paymentId) {
        if (appProperties.getRazorpay().isLiveConfigured()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Test signature helper disabled in live mode");
        }
        return computeHmacSha256(orderId + "|" + paymentId, getEffectiveSecret());
    }

    private String getEffectiveSecret() {
        if (appProperties.getRazorpay().isLiveConfigured()) {
            return appProperties.getRazorpay().getKeySecret();
        }
        return appProperties.getJwt().getSecret();
    }

    private String computeHmacSha256(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(raw);
        } catch (Exception ex) {
            throw new IllegalStateException("HMAC-SHA256 calculation failed", ex);
        }
    }
}

