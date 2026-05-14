package com.parkease.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * VerifyPaymentRequest — sent by client after Razorpay payment modal closes.
 *
 * Razorpay sends these three values to the frontend
 * after payment is completed.
 * Frontend must forward ALL three to backend for verification.
 *
 * SECURITY: Never trust these values blindly.
 * Always verify HMAC SHA256 signature server-side.
 */
@Data
public class VerifyPaymentRequest {

    @NotNull(message = "Payment ID is required")
    private Long paymentId;            // Our internal DB payment ID

    @NotBlank(message = "Razorpay Order ID is required")
    private String razorpayOrderId;    // e.g. order_ABC123

    @NotBlank(message = "Razorpay Payment ID is required")
    private String razorpayPaymentId;  // e.g. pay_XYZ789

    @NotBlank(message = "Razorpay Signature is required")
    private String razorpaySignature;  // HMAC SHA256 signature
}