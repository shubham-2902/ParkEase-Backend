package com.parkease.parkinglot.service;

import com.parkease.parkinglot.dto.request.*;
import com.parkease.parkinglot.dto.response.ParkingLotResponse;
import com.parkease.parkinglot.enums.LotStatus;

import java.util.List;

public interface ParkingLotService {

    // Manager operations
    ParkingLotResponse createLot(CreateParkingLotRequest request, Long managerId);
    ParkingLotResponse updateLot(Long lotId, UpdateParkingLotRequest request, Long managerId);
    void               deleteLot(Long lotId, Long managerId);
    ParkingLotResponse toggleOpen(Long lotId, Long managerId);
    List<ParkingLotResponse> getLotsByManager(Long managerId);

    // Driver / Public operations
    ParkingLotResponse       getLotById(Long lotId);
    List<ParkingLotResponse> getLotsByCity(String city);
    List<ParkingLotResponse> getNearbyLots(double latitude, double longitude,
                                            double radiusKm);
    List<ParkingLotResponse> searchLots(String keyword);
    List<ParkingLotResponse> getAllApprovedLots();

    // Admin operations
    ParkingLotResponse approveLot(Long lotId, String adminNote);
    ParkingLotResponse rejectLot(Long lotId, String reason);
    ParkingLotResponse suspendLot(Long lotId);
    List<ParkingLotResponse> getLotsByStatus(LotStatus status);
    List<ParkingLotResponse> getAllLots();

    // Internal — called by booking-service via Feign
    void decrementAvailableSpots(Long lotId);
    void incrementAvailableSpots(Long lotId);
}