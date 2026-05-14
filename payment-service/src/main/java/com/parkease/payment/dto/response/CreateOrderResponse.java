package com.parkease.payment.dto.response;

import lombok.*;

/**
 * CreateOrderResponse — returned after Razorpay order creation.
 *
 * Frontend uses razorpayOrderId and razorpayKeyId
 * to open the Razorpay payment modal.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrderResponse {

    private Long   paymentId;        // Our internal DB payment ID
    private String razorpayOrderId;  // Pass to frontend for modal
    private String razorpayKeyId;    // Pass to frontend for modal
    private Double amount;           // Amount in INR (display)
    private Long   amountInPaise;    // Amount × 100 (for Razorpay)
    private String currency;
    private String description;
    private String status;
}