package com.moviebooking.movie_booking_backend.payment;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
public class SignatureVerifier {

    @Value("${razorpay.key-secret}")
    private String keySecret;

    @Value("${razorpay.webhook-secret}")
    private String webhookSecret;

    // Razorpay signs "orderId|paymentId" with your key secret
    public boolean isValidPaymentSignature(String orderId, String paymentId, String signature) {
        if (keySecret.isBlank() || signature == null) {
            return false;
        }
        String expected = hmacSha256Hex((orderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8), keySecret);
        return constantTimeEquals(expected, signature);
    }

    // webhooks are signed over the exact raw request body with the webhook secret
    public boolean isValidWebhookSignature(byte[] rawBody, String signature) {
        if (webhookSecret.isBlank() || signature == null) {
            return false;
        }
        return constantTimeEquals(hmacSha256Hex(rawBody, webhookSecret), signature);
    }

    private String hmacSha256Hex(byte[] data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not compute HMAC", e);
        }
    }

    private boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
