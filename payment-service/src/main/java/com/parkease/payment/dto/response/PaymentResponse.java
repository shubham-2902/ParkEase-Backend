package com.parkease.payment.dto.response;

import com.parkease.payment.enums.PaymentMode;
import com.parkease.payment.enums.PaymentStatus;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {

    private Long          id;
    private Long          bookingId;
    private Long          userId;
    private Long          lotId;
    private Long          vehicleId;
    private Double        amount;
    private PaymentStatus status;
    private PaymentMode   mode;
    private String        currency;
    private String        description;

    // Razorpay fields
    private String        razorpayOrderId;
    private String        razorpayPaymentId;

    private LocalDateTime paidAt;
    private LocalDateTime createdAt;
}