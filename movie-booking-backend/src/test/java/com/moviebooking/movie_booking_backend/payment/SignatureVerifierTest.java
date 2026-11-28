package com.moviebooking.movie_booking_backend.payment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import static org.assertj.core.api.Assertions.assertThat;

class SignatureVerifierTest {

    private static final String KEY_SECRET = "key_secret_for_tests";
    private static final String WEBHOOK_SECRET = "webhook_secret_for_tests";

    private SignatureVerifier verifier;

    @BeforeEach
    void setUp() {
        verifier = new SignatureVerifier();
        ReflectionTestUtils.setField(verifier, "keySecret", KEY_SECRET);
        ReflectionTestUtils.setField(verifier, "webhookSecret", WEBHOOK_SECRET);
    }

    private static String hmac(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void acceptsTheCorrectPaymentSignature() throws Exception {
        String signature = hmac("order_1|pay_1", KEY_SECRET);
        assertThat(verifier.isValidPaymentSignature("order_1", "pay_1", signature)).isTrue();
    }

    @Test
    void rejectsASignatureMadeForADifferentPayment() throws Exception {
        String signature = hmac("order_1|pay_1", KEY_SECRET);
        assertThat(verifier.isValidPaymentSignature("order_1", "pay_2", signature)).isFalse();
    }

    @Test
    void rejectsSignatureMadeWithTheWrongSecret() throws Exception {
        String forged = hmac("order_1|pay_1", "attacker_guess");
        assertThat(verifier.isValidPaymentSignature("order_1", "pay_1", forged)).isFalse();
    }

    @Test
    void rejectsMissingSignature() {
        assertThat(verifier.isValidPaymentSignature("order_1", "pay_1", null)).isFalse();
    }

    @Test
    void rejectsEverythingWhenTheSecretIsNotConfigured() throws Exception {
        ReflectionTestUtils.setField(verifier, "keySecret", "");
        String signature = hmac("order_1|pay_1", KEY_SECRET);   // a signature made with a real key
        assertThat(verifier.isValidPaymentSignature("order_1", "pay_1", signature)).isFalse();
    }

    @Test
    void acceptsAWebhookSignedOverTheExactBody() throws Exception {
        String body = "{\"event\":\"payment.captured\"}";
        String signature = hmac(body, WEBHOOK_SECRET);
        assertThat(verifier.isValidWebhookSignature(body.getBytes(StandardCharsets.UTF_8), signature)).isTrue();
    }

    @Test
    void rejectsAWebhookWhoseBodyWasChanged() throws Exception {
        String signature = hmac("{\"amount\":100}", WEBHOOK_SECRET);
        byte[] tampered = "{\"amount\":999999}".getBytes(StandardCharsets.UTF_8);
        assertThat(verifier.isValidWebhookSignature(tampered, signature)).isFalse();
    }
}
