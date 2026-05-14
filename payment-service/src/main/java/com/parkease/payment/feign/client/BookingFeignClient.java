package com.parkease.payment.feign.client;

import com.parkease.payment.feign.dto.BookingResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

/**
 * Feign client → booking-service
 *
 * payment-service depends on booking-service.
 * Called to verify booking exists and get fare
 * before processing payment.
 */
@FeignClient(name = "booking-service",
             path = "/api/v1/bookings")
public interface BookingFeignClient {

    @GetMapping("/{bookingId}")
    BookingResponse getBookingById(@PathVariable Long bookingId);
}