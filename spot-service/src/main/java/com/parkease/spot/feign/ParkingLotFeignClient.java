package com.parkease.spot.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

/**
 * Feign client to call parkinglot-service.
 *
 * When spots are added in bulk, we don't need to update lot spot count
 * (totalSpots is set during lot creation).
 * This client is used for future extensions.
 *
 * Note: booking-service is the primary caller of
 * parkinglot-service's decrement/increment endpoints.
 */
@FeignClient(name = "parkinglot-service",
             path = "/api/v1/lots")
public interface ParkingLotFeignClient {

    @PutMapping("/{lotId}/decrement")
    void decrementAvailableSpots(@PathVariable Long lotId);

    @PutMapping("/{lotId}/increment")
    void incrementAvailableSpots(@PathVariable Long lotId);
}