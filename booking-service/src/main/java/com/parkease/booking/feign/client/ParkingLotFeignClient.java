package com.parkease.booking.feign.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

/**
 * Feign client → parkinglot-service
 *
 * Called to keep available spot count in sync.
 */
import com.parkease.booking.feign.dto.ParkingLotResponse;

@FeignClient(name = "parkinglot-service",
             path = "/api/v1/lots")
public interface ParkingLotFeignClient {

    @GetMapping("/{lotId}")
    ParkingLotResponse getLotById(@PathVariable("lotId") Long lotId);


    @PutMapping("/{lotId}/decrement")
    void decrementAvailableSpots(@PathVariable Long lotId);

    @PutMapping("/{lotId}/increment")
    void incrementAvailableSpots(@PathVariable Long lotId);
}