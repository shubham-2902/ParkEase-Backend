package com.parkease.vehicle.service;

import com.parkease.vehicle.dto.request.*;
import com.parkease.vehicle.dto.response.VehicleResponse;
import com.parkease.vehicle.enums.VehicleType;

import java.util.List;

public interface VehicleService {

    // Driver operations
    VehicleResponse       registerVehicle(RegisterVehicleRequest request,
                                           Long ownerId);
    VehicleResponse       getVehicleById(Long vehicleId, Long userId);
    VehicleResponse       getVehicleByPlate(String licensePlate, Long userId);
    List<VehicleResponse> getVehiclesByOwner(Long ownerId);
    List<VehicleResponse> getActiveVehiclesByOwner(Long ownerId);
    VehicleResponse       updateVehicle(Long vehicleId,
                                         UpdateVehicleRequest request,
                                         Long ownerId);
    void                  deleteVehicle(Long vehicleId, Long ownerId);
    VehicleResponse       markAsEV(Long vehicleId, Long ownerId);
    Long                  countVehiclesByOwner(Long ownerId);

    // Admin / Internal operations
    List<VehicleResponse> getAllVehicles();
    List<VehicleResponse> getVehiclesByType(VehicleType vehicleType);
    List<VehicleResponse> getAllEVVehicles();

    // Internal endpoints called by booking-service via Feign
    String  getVehicleType(Long vehicleId);
    Boolean isEVVehicle(Long vehicleId);
}