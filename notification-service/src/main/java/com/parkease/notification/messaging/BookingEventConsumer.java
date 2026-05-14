package com.parkease.notification.messaging;

import com.parkease.notification.dto.request.SendNotificationRequest;
import com.parkease.notification.enums.NotificationChannel;
import com.parkease.notification.enums.NotificationType;
import com.parkease.notification.service.EmailService;
import com.parkease.notification.service.NotificationService;
import com.parkease.notification.service.SmsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * BookingEventConsumer — listens to booking lifecycle events.
 *
 * Consumes from: parkease.notification.queue
 *
 * Events handled:
 *  BOOKING_CREATED      → confirmation notification
 *  BOOKING_CHECKED_IN   → check-in alert
 *  BOOKING_CHECKED_OUT  → checkout summary
 *  BOOKING_CANCELLED    → cancellation alert
 *  BOOKING_EXTENDED     → extension notification
 *  BOOKING_EXPIRED      → expiry notification
 *
 * Note: In-app notification is always saved.
 * Email + SMS sent if recipient details are available in event.
 * (In production: fetch user email/phone from auth-service via Feign)
 */
@Component
public class BookingEventConsumer {

    private static final Logger logger =
        LoggerFactory.getLogger(BookingEventConsumer.class);

    @Autowired private NotificationService notificationService;
    @Autowired private EmailService        emailService;
    @Autowired private SmsService          smsService;

    @RabbitListener(
        queues = "${app.rabbitmq.booking-notification-queue}")
    public void handleBookingEvent(Map<String, Object> event) {

        String eventType = (String) event.get("eventType");
        logger.info("Received booking event: {}", eventType);

        Long   bookingId     = toLong(event.get("bookingId"));
        Long   userId        = toLong(event.get("userId"));
        Long   lotId         = toLong(event.get("lotId"));
        Double totalFare     = toDouble(event.get("totalFare"));
        Double estimatedFare = toDouble(event.get("estimatedFare"));
        String vehiclePlate  = (String) event.get("vehiclePlate");

        String email = (String) event.get("recipientEmail");
        String phone = (String) event.get("recipientPhone");

        switch (eventType) {

            // ── Booking Created ────────────────────────────────────
            case "BOOKING_CREATED" -> {
                sendMultiChannelNotification(
                    userId, email, phone,
                    NotificationType.BOOKING_CONFIRMED,
                    "Booking Confirmed! 🅿️",
                    "Your parking spot has been reserved. " +
                    "Booking ID: #" + bookingId,
                    bookingId, "BOOKING"
                );

                logger.info("Booking confirmation notification " +
                    "sent for booking {}", bookingId);
            }

            // ── Check In ───────────────────────────────────────────
            case "BOOKING_CHECKED_IN" -> {
                sendMultiChannelNotification(
                    userId, email, phone,
                    NotificationType.CHECK_IN_ALERT,
                    "Checked In Successfully ✅",
                    "You have checked in. " +
                    "Booking ID: #" + bookingId +
                    " | Vehicle: " + vehiclePlate,
                    bookingId, "BOOKING"
                );

                logger.info("Check-in notification sent " +
                    "for booking {}", bookingId);
            }

            // ── Check Out ──────────────────────────────────────────
            case "BOOKING_CHECKED_OUT" -> {
                String fareText = totalFare != null
                    ? "₹" + String.format("%.2f", totalFare)
                    : "calculating...";

                sendMultiChannelNotification(
                    userId, email, phone,
                    NotificationType.CHECK_OUT_SUMMARY,
                    "Checkout Complete 🚗",
                    "Checkout successful. Total fare: " + fareText +
                    " | Booking: #" + bookingId,
                    bookingId, "BOOKING"
                );

                logger.info("Checkout notification sent " +
                    "for booking {}", bookingId);
            }

            // ── Cancelled ──────────────────────────────────────────
            case "BOOKING_CANCELLED" -> {
                sendMultiChannelNotification(
                    userId, email, phone,
                    NotificationType.BOOKING_CANCELLED,
                    "Booking Cancelled ❌",
                    "Booking #" + bookingId + " has been cancelled. " +
                    "Refund will be processed if applicable.",
                    bookingId, "BOOKING"
                );

                logger.info("Cancellation notification sent " +
                    "for booking {}", bookingId);
            }

            // ── Extended ───────────────────────────────────────────
            case "BOOKING_EXTENDED" -> {
                sendMultiChannelNotification(
                    userId, email, phone,
                    NotificationType.BOOKING_EXTENDED,
                    "Booking Extended ⏰",
                    "Booking #" + bookingId +
                    " duration has been extended.",
                    bookingId, "BOOKING"
                );
            }

            // ── Expired ────────────────────────────────────────────
            case "BOOKING_EXPIRED" -> {
                sendMultiChannelNotification(
                    userId, email, phone,
                    NotificationType.BOOKING_EXPIRED,
                    "Booking Expired ⚠️",
                    "Booking #" + bookingId +
                    " was auto-cancelled due to no check-in " +
                    "within the grace period.",
                    bookingId, "BOOKING"
                );
            }

            default -> logger.debug(
                "Unhandled booking event: {}", eventType);
        }
    }

    // ── Helper: Send Multi-Channel Notification ────────────────────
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
            logger.error("Failed to send multi-channel notification: {}",
                e.getMessage());
        }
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