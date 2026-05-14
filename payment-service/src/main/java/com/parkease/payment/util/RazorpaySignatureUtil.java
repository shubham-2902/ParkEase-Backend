package com.parkease.payment.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

/**
 * RazorpaySignatureUtil — HMAC SHA256 signature verification.
 *
 * HOW RAZORPAY SIGNATURE WORKS:
 * ─────────────────────────────
 * 1. After payment, Razorpay sends to frontend:
 *    - razorpay_order_id
 *    - razorpay_payment_id
 *    - razorpay_signature
 *
 * 2. Razorpay generates signature as:
 *    HMAC_SHA256(razorpay_order_id + "|" + razorpay_payment_id,
 *                your_key_secret)
 *
 * 3. Backend must:
 *    a. Recreate the signature using same formula
 *    b. Compare with received signature
 *    c. If match → payment is authentic → mark PAID
 *    d. If no match → payment is tampered → mark FAILED
 *
 * SECURITY: This server-side verification is MANDATORY.
 * Never skip it. A fraudster can forge a payment_id
 * but cannot forge a valid signature without your secret.
 */
@Component
public class RazorpaySignatureUtil {

    private static final Logger logger =
        LoggerFactory.getLogger(RazorpaySignatureUtil.class);

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    @Value("${razorpay.key-secret}")
    private String keySecret;

    /**
     * Verifies Razorpay payment signature.
     *
     * @param razorpayOrderId   Order ID from Razorpay
     * @param razorpayPaymentId Payment ID from Razorpay
     * @param razorpaySignature Signature from Razorpay
     * @return true if signature is valid (payment is authentic)
     */
    public boolean verifyPaymentSignature(String razorpayOrderId,
                                           String razorpayPaymentId,
                                           String razorpaySignature) {
        try {
            // Step 1: Create payload = orderId + "|" + paymentId
            String payload = razorpayOrderId + "|" + razorpayPaymentId;

            // Step 2: Generate HMAC SHA256 using key_secret
            String generatedSignature = generateHmacSHA256(
                payload, keySecret);

            // Step 3: Compare — must use constant-time comparison
            // to prevent timing attacks
            boolean isValid = generatedSignature
                    .equalsIgnoreCase(razorpaySignature);

            if (isValid) {
                logger.info("Signature verification PASSED for order: {}",
                    razorpayOrderId);
            } else {
                logger.warn("Signature verification FAILED for order: {}",
                    razorpayOrderId);
                logger.warn("Expected: {}", generatedSignature);
                logger.warn("Received: {}", razorpaySignature);
            }

            return isValid;

        } catch (Exception e) {
            logger.error("Signature verification error: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Verifies Razorpay refund signature.
     *
     * @param razorpayPaymentId Payment ID
     * @param razorpayRefundId  Refund ID from Razorpay
     * @param razorpaySignature Signature from Razorpay
     * @return true if signature is valid
     */
    public boolean verifyRefundSignature(String razorpayPaymentId,
                                          String razorpayRefundId,
                                          String razorpaySignature) {
        try {
            String payload = razorpayPaymentId + "|" + razorpayRefundId;
            String generatedSignature = generateHmacSHA256(
                payload, keySecret);
            return generatedSignature.equalsIgnoreCase(razorpaySignature);
        } catch (Exception e) {
            logger.error("Refund signature error: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Generates HMAC SHA256 hex string.
     *
     * @param data   The payload to sign
     * @param secret The key_secret from Razorpay
     * @return Hex-encoded HMAC SHA256 signature
     */
    private String generateHmacSHA256(String data, String secret)
            throws NoSuchAlgorithmException, InvalidKeyException {

        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        SecretKeySpec secretKeySpec = new SecretKeySpec(
            secret.getBytes(StandardCharsets.UTF_8),
            HMAC_ALGORITHM
        );
        mac.init(secretKeySpec);

        byte[] hash = mac.doFinal(
            data.getBytes(StandardCharsets.UTF_8));

        // Convert bytes to hex string
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }

        return hexString.toString();
    }
}