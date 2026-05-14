package com.parkease.notification.messaging;

import com.parkease.notification.dto.request.SendNotificationRequest;
import com.parkease.notification.enums.NotificationChannel;
import com.parkease.notification.enums.NotificationType;
import com.parkease.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * PaymentEventConsumer — listens to payment events from payment-service.
 *
 * Consumes from: parkease.payment.notification.queue
 *
 * Events handled:
 *  PAYMENT_ORDER_CREATED → notify driver to complete payment
 *  PAYMENT_SUCCESS       → send receipt notification
 *  PAYMENT_FAILED        → alert driver about failure
 */
@Component
public class PaymentEventConsumer {

    private static final Logger logger =
        LoggerFactory.getLogger(PaymentEventConsumer.class);

    @Autowired
    private NotificationService notificationService;

    @RabbitListener(
        queues = "${app.rabbitmq.payment-notification-queue}")
    public void handlePaymentEvent(Map<String, Object> event) {

        String eventType = (String) event.get("eventType");
        logger.info("Received payment event: {}", eventType);

        Long   userId       = toLong(event.get("userId"));
        Long   paymentId    = toLong(event.get("paymentId"));
        Long   bookingId    = toLong(event.get("bookingId"));
        Double amount       = toDouble(event.get("amount"));
        String razorpayId   = (String) event.get("razorpayPaymentId");
        String orderId      = (String) event.get("razorpayOrderId");

        String email = (String) event.get("recipientEmail");
        String phone = (String) event.get("recipientPhone");

        switch (eventType) {

            // ── Order Created — Driver needs to pay ───────────────
            case "PAYMENT_ORDER_CREATED" -> {
                sendMultiChannelNotification(
                    userId, email, phone,
                    NotificationType.PAYMENT_SUCCESS,
                    "Complete Your Payment 💳",
                    "Your parking order is ready. " +
                    "Amount: ₹" + formatAmount(amount) +
                    " | Order ID: " + orderId,
                    paymentId, "PAYMENT"
                );
            }

            // ── Payment Success ────────────────────────────────────
            case "PAYMENT_SUCCESS" -> {
                sendMultiChannelNotification(
                    userId, email, phone,
                    NotificationType.PAYMENT_SUCCESS,
                    "Payment Successful 💳✅",
                    "Payment of ₹" + formatAmount(amount) +
                    " received for Booking #" + bookingId +
                    " | TxnID: " + razorpayId,
                    paymentId, "PAYMENT"
                );

                logger.info("Payment success notification " +
                    "sent for payment {}", paymentId);
            }

            // ── Payment Failed ─────────────────────────────────────
            case "PAYMENT_FAILED" -> {
                sendMultiChannelNotification(
                    userId, email, phone,
                    NotificationType.PAYMENT_FAILED,
                    "Payment Failed ❌",
                    "Payment verification failed for Booking #" +
                    bookingId + ". Please retry or contact support.",
                    paymentId, "PAYMENT"
                );

                logger.warn("Payment failed notification " +
                    "sent for payment {}", paymentId);
            }


            default -> logger.debug(
                "Unhandled payment event: {}", eventType);
        }
    }

    private void sendMultiChannelNotification(Long recipientId,
                                               String email,
                                               String phone,
                                               NotificationType type,
                                               String title,
                                               String message,
                                               Long relatedId,
                                               String relatedType) {
        try {
            SendNotificationRequest request =
                new SendNotificationRequest();
            request.setRecipientId(recipientId);
            request.setRecipientEmail(email);
            request.setRecipientPhone(phone);
            request.setType(type);
            request.setTitle(title);
            request.setMessage(message);
            request.setChannel(NotificationChannel.ALL);
            request.setRelatedId(relatedId);
            request.setRelatedType(relatedType);

            notificationService.sendNotification(request);
        } catch (Exception e) {
            logger.error("Failed to send multi-channel payment notification: {}",
                e.getMessage());
        }
    }

    private String formatAmount(Double amount) {
        if (amount == null) return "0.00";
        return String.format("%.2f", amount);
    }

    private Long toLong(Object value) {
        if (value == null) return null;
        return Long.valueOf(value.toString());
    }

    private Double toDouble(Object value) {
        if (value == null) return null;
        return Double.valueOf(value.toString());
    }
}