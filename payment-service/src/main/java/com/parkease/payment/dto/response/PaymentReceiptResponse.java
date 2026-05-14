package com.parkease.payment.dto.response;

import com.parkease.payment.enums.PaymentMode;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentReceiptResponse {

    private String        receiptNumber;
    private LocalDateTime generatedAt;
    private Long          paymentId;
    private Long          bookingId;
    private String        razorpayOrderId;
    private String        razorpayPaymentId;
    private Double        amount;
    private String        currency;
    private PaymentMode   mode;
    private LocalDateTime paidAt;
    private Long          userId;
    private Long          lotId;
    private String        status;
}