package com.parkease.spot.service;

import com.parkease.spot.dto.request.*;
import com.parkease.spot.dto.response.SpotResponse;
import com.parkease.spot.enums.SpotStatus;
import com.parkease.spot.enums.SpotType;
import com.parkease.spot.enums.VehicleType;

import java.util.List;

public interface SpotService {

    // Single spot creation
    SpotResponse createSpot(CreateSpotRequest request);

    // Bulk spot creation
    List<SpotResponse> createBulkSpots(BulkCreateSpotRequest request);

    // Read operations
    SpotResponse             getSpotById(Long spotId);
    List<SpotResponse>       getSpotsByLot(Long lotId);
    List<SpotResponse>       getAvailableSpots(Long lotId);
    List<SpotResponse>       getSpotsByType(Long lotId, SpotType spotType);
    List<SpotResponse>       getSpotsByVehicleType(Long lotId, VehicleType vehicleType);
    List<SpotResponse>       getEVSpots(Long lotId);
    List<SpotResponse>       getHandicappedSpots(Long lotId);
    List<SpotResponse>       getSpotsByFloor(Long lotId, Integer floor);
    List<SpotResponse>       filterSpots(Long lotId, SpotStatus status,
                                          SpotType spotType, VehicleType vehicleType,
                                          Boolean isEV, Boolean isHandicapped);

    // Update / Delete
    SpotResponse updateSpot(Long spotId, UpdateSpotRequest request);
    void         deleteSpot(Long spotId);

    // Count
    Long countAvailableSpots(Long lotId);
    Long countTotalSpots(Long lotId);

    // Status lifecycle — called internally by booking-service via Feign
    SpotResponse reserveSpot(Long spotId, Long bookingId);
    SpotResponse occupySpot(Long spotId, Long bookingId);
    SpotResponse releaseSpot(Long spotId);
    SpotResponse setMaintenance(Long spotId);
}