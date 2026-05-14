package com.parkease.booking.feign.client;

import com.parkease.booking.feign.dto.SpotResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

/**
 * Feign client → spot-service
 *
 * Called to:
 * 1. Get spot price and details before booking
 * 2. Reserve spot on booking creation
 * 3. Occupy spot on check-in
 * 4. Release spot on checkout or cancellation
 */
@FeignClient(name = "spot-service",
             path = "/api/v1/spots")
public interface SpotFeignClient {

    @GetMapping("/{spotId}")
    SpotResponse getSpotById(@PathVariable Long spotId);

    @PutMapping("/{spotId}/reserve")
    SpotResponse reserveSpot(@PathVariable Long spotId,
                              @RequestParam Long bookingId);

    @PutMapping("/{spotId}/occupy")
    SpotResponse occupySpot(@PathVariable Long spotId,
                             @RequestParam Long bookingId);

    @PutMapping("/{spotId}/release")
    SpotResponse releaseSpot(@PathVariable Long spotId);
}