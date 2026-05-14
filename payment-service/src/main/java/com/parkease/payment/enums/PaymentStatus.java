package com.parkease.payment.enums;

/**
 * PaymentStatus — full lifecycle including Razorpay states.
 *
 * ORDER_CREATED      → Razorpay order created, waiting for payment
 * PENDING            → Payment initiated on frontend
 * PAID               → Signature verified, payment confirmed
 * FAILED             → Signature invalid or gateway error
 */
public enum PaymentStatus {
    ORDER_CREATED,
    PENDING,
    PAID,
    FAILED
}