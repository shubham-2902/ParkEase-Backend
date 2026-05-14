package com.parkease.booking.messaging;

import com.parkease.booking.entity.Booking;
import com.parkease.booking.event.BookingEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * BookingEventPublisher — publishes events to RabbitMQ.
 *
 * Every booking lifecycle event is published to:
 *  1. notification-service (all events)
 *  2. analytics-service    (all events)
 *  3. payment-service      (ONLY checkout + cancellation)
 *
 * This is how payment-service gets triggered —
 * NOT via Feign from booking-service.
 */
@Component
public class BookingEventPublisher {

    private static final Logger logger =
        LoggerFactory.getLogger(BookingEventPublisher.class);

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.notification-routing-key}")
    private String notificationRoutingKey;

    @Value("${app.rabbitmq.analytics-routing-key}")
    private String analyticsRoutingKey;

    @Value("${app.rabbitmq.payment-routing-key}")
    private String paymentRoutingKey;

    public void publishBookingEvent(Booking booking, String eventType, String email, String phone) {
        BookingEvent event = buildEvent(booking, eventType, email, phone);

        // Always publish to notification and analytics
        publishTo(notificationRoutingKey, event, "notification");
        publishTo(analyticsRoutingKey,    event, "analytics");

        // Only publish to payment on checkout and cancellation
        if ("BOOKING_CHECKED_OUT".equals(eventType)
                || "BOOKING_CANCELLED".equals(eventType)
                || "BOOKING_EXPIRED".equals(eventType)) {
            publishTo(paymentRoutingKey, event, "payment");
        }
    }

    private void publishTo(String routingKey,
                            BookingEvent event,
                            String queueName) {
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event);
            logger.info("Published {} to {} queue for booking {}",
                event.getEventType(), queueName, event.getBookingId());
        } catch (Exception e) {
            logger.error("Failed to publish to {} queue: {}",
                queueName, e.getMessage());
        }
    }

    private BookingEvent buildEvent(Booking booking, String eventType, String email, String phone) {
        return BookingEvent.builder()
                .eventType(eventType)
                .bookingId(booking.getId())
                .userId(booking.getUserId())
                .vehicleId(booking.getVehicleId())
                .lotId(booking.getLotId())
                .spotId(booking.getSpotId())
                .vehiclePlate(booking.getVehiclePlate())
                .vehicleType(booking.getVehicleType())
                .bookingType(booking.getBookingType().name())
                .status(booking.getStatus().name())
                .startTime(booking.getStartTime())
                .endTime(booking.getEndTime())
                .checkInTime(booking.getCheckInTime())
                .checkOutTime(booking.getCheckOutTime())
                .totalFare(booking.getTotalFare())
                .pricePerHour(booking.getPricePerHour())
                .notes(booking.getNotes())
                .recipientEmail(email)
                .recipientPhone(phone)
                .eventTimestamp(LocalDateTime.now())
                .build();
    }
}