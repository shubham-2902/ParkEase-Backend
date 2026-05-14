package com.parkease.payment.messaging;

import com.parkease.payment.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * BookingEventConsumer — listens to booking events from booking-service.
 *
 * Consumes from: parkease.payment.events.queue
 *
 * BOOKING_CHECKED_OUT → auto-create Razorpay order
 *   Driver completes payment on frontend using returned orderId
 *
 * BOOKING_CANCELLED → auto-process refund if payment exists
 *   Calls Razorpay refund API automatically
 */
@Component
public class BookingEventConsumer {

    private static final Logger logger =
        LoggerFactory.getLogger(BookingEventConsumer.class);

    @Autowired
    private PaymentService paymentService;

    @RabbitListener(queues = "${app.rabbitmq.booking-events-queue}")
    public void handleBookingEvent(Map<String, Object> event) {

        String eventType = (String) event.get("eventType");
        logger.info("Received booking event: {}", eventType);

        switch (eventType) {

            case "BOOKING_CHECKED_OUT" -> {
                Long   bookingId = toLong(event.get("bookingId"));
                Long   userId    = toLong(event.get("userId"));
                Long   lotId     = toLong(event.get("lotId"));
                Long   vehicleId = toLong(event.get("vehicleId"));
                Double totalFare = toDouble(event.get("totalFare"));

                if (totalFare == null || totalFare <= 0) {
                    logger.warn("Invalid fare for booking {}: {}",
                        bookingId, totalFare);
                    return;
                }

                logger.info("Auto-creating Razorpay order for " +
                    "booking {} fare ₹{}", bookingId, totalFare);

                paymentService.processCheckoutPayment(
                    bookingId, userId, lotId, vehicleId, totalFare);
            }


            default -> logger.debug(
                "Ignoring booking event: {}", eventType);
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