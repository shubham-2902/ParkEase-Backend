package com.parkease.analytics.messaging;

import com.parkease.analytics.entity.BookingLog;
import com.parkease.analytics.entity.OccupancyLog;
import com.parkease.analytics.repository.BookingLogRepository;
import com.parkease.analytics.repository.OccupancyLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Optional;

/**
 * BookingEventConsumer — consumes ALL booking events from RabbitMQ.
 *
 * For each event:
 * 1. Saves a BookingLog record (raw event data)
 * 2. Updates OccupancyLog snapshot for the lot
 *
 * This is the ONLY data input for analytics-service.
 * It has NO Feign calls — pure event-driven.
 */
@Component
public class BookingEventConsumer {

    private static final Logger logger =
        LoggerFactory.getLogger(BookingEventConsumer.class);

    private static final DateTimeFormatter DTF =
        DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private static final String CHECK_IN_TIME = "checkInTime";

    private final BookingLogRepository    bookingLogRepository;
    private final OccupancyLogRepository  occupancyLogRepository;

    public BookingEventConsumer(BookingLogRepository bookingLogRepository, 
                                 OccupancyLogRepository occupancyLogRepository) {
        this.bookingLogRepository = bookingLogRepository;
        this.occupancyLogRepository = occupancyLogRepository;
    }

    @RabbitListener(queues = "${app.rabbitmq.analytics-queue}")
    public void handleBookingEvent(Map<String, Object> event) {

        String eventType = (String) event.get("eventType");
        logger.info("Analytics received event: {}", eventType);

        try {
            // ── Step 1: Save raw booking log ──────────────────────
            BookingLog log = buildBookingLog(event, eventType);
            bookingLogRepository.save(log);
            logger.debug("BookingLog saved for event {} booking {}",
                eventType, log.getBookingId());

            // ── Step 2: Update occupancy snapshot ─────────────────
            updateOccupancySnapshot(event, eventType);

        } catch (Exception e) {
            logger.error("Failed to process analytics event {}: {}",
                eventType, e.getMessage(), e);
            // Do NOT re-throw — analytics failure should not
            // affect other consumers
        }
    }

    // ── Build BookingLog from event map ───────────────────────────
    private BookingLog buildBookingLog(Map<String, Object> event,
                                        String eventType) {
        BookingLog.BookingLogBuilder builder = BookingLog.builder()
                .bookingId(toLong(event.get("bookingId")))
                .userId(toLong(event.get("userId")))
                .lotId(toLong(event.get("lotId")))
                .spotId(toLong(event.get("spotId")))
                .vehicleId(toLong(event.get("vehicleId")))
                .vehiclePlate((String) event.get("vehiclePlate"))
                .vehicleType((String) event.get("vehicleType"))
                .bookingType((String) event.get("bookingType"))
                .eventType(eventType)
                .status((String) event.get("status"))
                .totalFare(toDouble(event.get("totalFare")))
                .pricePerHour(toDouble(event.get("pricePerHour")));

        // Parse time fields
        if (event.get("startTime") != null) {
            builder.startTime(parseDateTime(
                event.get("startTime").toString()));
        }
        if (event.get("endTime") != null) {
            builder.endTime(parseDateTime(
                event.get("endTime").toString()));
        }
        if (event.get(CHECK_IN_TIME) != null) {
            builder.checkInTime(parseDateTime(
                event.get(CHECK_IN_TIME).toString()));
        }
        if (event.get("checkOutTime") != null) {
            LocalDateTime checkOut = parseDateTime(
                event.get("checkOutTime").toString());
            builder.checkOutTime(checkOut);

            // Compute duration in minutes on checkout
            LocalDateTime checkIn = event.get(CHECK_IN_TIME) != null
                ? parseDateTime(event.get(CHECK_IN_TIME).toString())
                : null;
            if (checkIn != null) {
                long minutes = java.time.Duration
                    .between(checkIn, checkOut).toMinutes();
                builder.durationMinutes(minutes);
            }
        }

        return builder.build();
    }

    // ── Update Occupancy Snapshot ─────────────────────────────────
    private void updateOccupancySnapshot(Map<String, Object> event,
                                          String eventType) {
        Long lotId = toLong(event.get("lotId"));
        if (lotId == null) return;

        // Get latest snapshot to compute current occupancy
        Optional<OccupancyLog> latestOpt =
            occupancyLogRepository
                .findTopByLotIdOrderBySnapshotTimeDesc(lotId);

        int currentOccupied = latestOpt
                .map(OccupancyLog::getOccupiedSpots)
                .orElse(0);

        // Assume total spots is consistent with last snapshot
        int totalSpots = latestOpt
                .map(OccupancyLog::getTotalSpots)
                .orElse(100); // Default if no previous snapshot

        // Adjust occupied count based on event
        switch (eventType) {
            case "BOOKING_CREATED" -> currentOccupied =
                Math.min(currentOccupied + 1, totalSpots);

            case "BOOKING_CANCELLED",
                 "BOOKING_COMPLETED",
                 "BOOKING_CHECKED_OUT",
                 "BOOKING_EXPIRED"    -> currentOccupied =
                Math.max(currentOccupied - 1, 0);

            default -> {
                // BOOKING_CHECKED_IN, BOOKING_EXTENDED — no count change
                return;
            }
        }

        int availableSpots = totalSpots - currentOccupied;
        double occupancyRate = totalSpots > 0
            ? Math.round((double) currentOccupied
                / totalSpots * 100 * 100.0) / 100.0
            : 0.0;

        LocalDateTime now = LocalDateTime.now();

        OccupancyLog snapshot = OccupancyLog.builder()
                .lotId(lotId)
                .totalSpots(totalSpots)
                .occupiedSpots(currentOccupied)
                .availableSpots(availableSpots)
                .occupancyRate(occupancyRate)
                .hourOfDay(now.getHour())
                .dayOfWeek(now.getDayOfWeek().getValue())
                .triggerEvent(eventType)
                .snapshotTime(now)
                .build();

        occupancyLogRepository.save(snapshot);
        logger.debug("Occupancy snapshot saved for lot {}: {}% occupied",
            lotId, occupancyRate);
    }

    // ── Helpers ───────────────────────────────────────────────────

    private Long toLong(Object value) {
        if (value == null) return null;
        return Long.valueOf(value.toString());
    }

    private Double toDouble(Object value) {
        if (value == null) return null;
        return Double.valueOf(value.toString());
    }

    private LocalDateTime parseDateTime(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return LocalDateTime.parse(value, DTF);
        } catch (Exception e) {
            logger.warn("Failed to parse datetime: {}", value);
            return null;
        }
    }
}