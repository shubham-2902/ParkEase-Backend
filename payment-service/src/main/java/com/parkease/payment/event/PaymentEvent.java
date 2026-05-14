package com.parkease.payment.event;

import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * PaymentEvent — published to RabbitMQ after payment operations.
 *
 * eventType values:
 *  PAYMENT_ORDER_CREATED → Order created, waiting for user payment
 *  PAYMENT_SUCCESS       → Verified and paid successfully
 *  PAYMENT_FAILED        → Signature invalid or gateway error
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    private String        eventType;
    private Long          paymentId;
    private Long          bookingId;
    private Long          userId;
    private Long          lotId;
    private Long          vehicleId;
    private Double        amount;
    private String        status;
    private String        currency;
    private String        razorpayOrderId;
    private String        razorpayPaymentId;
    private String        recipientEmail;
    private String        recipientPhone;
    private LocalDateTime eventTimestamp;
}