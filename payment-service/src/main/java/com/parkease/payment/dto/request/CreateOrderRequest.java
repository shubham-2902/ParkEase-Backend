package com.parkease.payment.dto.request;

import com.parkease.payment.enums.PaymentMode;
import jakarta.validation.constraints.*;
import lombok.Data;

/**
 * CreateOrderRequest — sent by client to initiate Razorpay order.
 *
 * Flow:
 * Client → POST /payments/create-order
 *       → payment-service creates Razorpay order
 *       → returns razorpayOrderId to client
 *       → client opens Razorpay payment modal
 */
@Data
public class CreateOrderRequest {

    @NotNull(message = "Booking ID is required")
    private Long bookingId;

    @NotNull(message = "User ID is required")
    private Long userId;

    @NotNull(message = "Lot ID is required")
    private Long lotId;

    @NotNull(message = "Vehicle ID is required")
    private Long vehicleId;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.0", inclusive = false,
                message = "Amount must be greater than 0")
    private Double amount;

    private PaymentMode mode;
    private String      description;
}