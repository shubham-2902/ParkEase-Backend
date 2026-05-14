package com.parkease.booking.feign.client;

import com.parkease.booking.feign.dto.VehicleResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Feign client → vehicle-service
 *
 * booking-service depends on vehicle-service.
 * Called during booking creation to:
 * 1. Validate vehicle belongs to requesting driver
 * 2. Get vehicle plate and type for booking record
 * 3. Check EV status for spot compatibility
 */
@FeignClient(name = "vehicle-service",
             path = "/api/v1/vehicles")
public interface VehicleFeignClient {

    @GetMapping("/{vehicleId}")
    VehicleResponse getVehicleById(@PathVariable Long vehicleId);

    @GetMapping("/plate/{plate}")
    VehicleResponse getVehicleByPlate(@PathVariable String plate);

    @GetMapping("/{vehicleId}/is-ev")
    Map<String, Boolean> isEVVehicle(@PathVariable Long vehicleId);

    @GetMapping("/{vehicleId}/type")
    Map<String, String> getVehicleType(@PathVariable Long vehicleId);
}