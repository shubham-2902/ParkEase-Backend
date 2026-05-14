package com.parkease.payment.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class RazorpaySignatureUtilTest {

    private static final String SECRET = "test_secret";

    private RazorpaySignatureUtil razorpaySignatureUtil;

    @BeforeEach
    void setUp() {
        razorpaySignatureUtil = new RazorpaySignatureUtil();
        ReflectionTestUtils.setField(razorpaySignatureUtil, "keySecret", SECRET);
    }

    @Test
    void verifiesValidPaymentSignature() throws Exception {
        String signature = hmac("order_123|pay_456");

        boolean verified = razorpaySignatureUtil.verifyPaymentSignature("order_123", "pay_456", signature);

        assertThat(verified).isTrue();
    }

    @Test
    void rejectsInvalidPaymentSignature() {
        boolean verified = razorpaySignatureUtil.verifyPaymentSignature("order_123", "pay_456", "bad-signature");

        assertThat(verified).isFalse();
    }

    @Test
    void verifiesValidRefundSignature() throws Exception {
        String signature = hmac("pay_456|rfnd_789");

        boolean verified = razorpaySignatureUtil.verifyRefundSignature("pay_456", "rfnd_789", signature);

        assertThat(verified).isTrue();
    }

    @Test
    void rejectsInvalidRefundSignature() {
        boolean verified = razorpaySignatureUtil.verifyRefundSignature("pay_456", "rfnd_789", "bad-signature");

        assertThat(verified).isFalse();
    }

    private static String hmac(String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte b : hash) {
            String value = Integer.toHexString(0xff & b);
            if (value.length() == 1) {
                hex.append('0');
            }
            hex.append(value);
        }
        return hex.toString();
    }
}
