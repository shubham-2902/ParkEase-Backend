package com.parkease.booking.scheduler;

import com.parkease.booking.service.BookingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Runs every 5 minutes to auto-cancel expired pre-bookings.
 */
@Component
public class BookingExpiryScheduler {

    private static final Logger logger =
        LoggerFactory.getLogger(BookingExpiryScheduler.class);

    @Autowired
    private BookingService bookingService;

    @Scheduled(fixedRate = 300000) // every 5 minutes
    public void cancelExpiredBookings() {
        logger.info("Running booking expiry check...");
        try {
            bookingService.cancelExpiredBookings();
        } catch (Exception e) {
            logger.error("Error during expiry check: {}",
                e.getMessage(), e);
        }
    }
}