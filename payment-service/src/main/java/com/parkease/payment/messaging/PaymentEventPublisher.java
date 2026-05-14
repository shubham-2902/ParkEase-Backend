package com.parkease.payment.messaging;

import com.parkease.payment.entity.Payment;
import com.parkease.payment.event.PaymentEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * PaymentEventPublisher — publishes payment events to RabbitMQ.
 *
 * Publishes to notification-service queue for:
 * - PAYMENT_ORDER_CREATED → notify driver to complete payment
 * - PAYMENT_SUCCESS       → send receipt email/SMS
 * - PAYMENT_FAILED        → alert driver about failed payment
 */
@Component
public class PaymentEventPublisher {

    private static final Logger logger =
        LoggerFactory.getLogger(PaymentEventPublisher.class);

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.payment-notification-routing-key}")
    private String paymentRoutingKey;

    public void publishPaymentEvent(Payment payment, String eventType, String email, String phone) {
        PaymentEvent event = PaymentEvent.builder()
                .eventType(eventType)
                .paymentId(payment.getId())
                .bookingId(payment.getBookingId())
                .userId(payment.getUserId())
                .lotId(payment.getLotId())
                .vehicleId(payment.getVehicleId())
                .amount(payment.getAmount())
                .status(payment.getStatus().name())
                .currency(payment.getCurrency())
                .razorpayOrderId(payment.getRazorpayOrderId())
                .razorpayPaymentId(payment.getRazorpayPaymentId())
                .recipientEmail(email)
                .recipientPhone(phone)
                .eventTimestamp(LocalDateTime.now())
                .build();

        try {
            rabbitTemplate.convertAndSend(
                exchange, paymentRoutingKey, event);
            logger.info("Published {} event for payment {}",
                eventType, payment.getId());
        } catch (Exception e) {
            logger.error("Failed to publish payment event: {}",
                e.getMessage());
        }
    }
}