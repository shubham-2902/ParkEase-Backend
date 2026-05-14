package com.parkease.vehicle.service.impl;

import com.parkease.vehicle.dto.request.*;
import com.parkease.vehicle.dto.response.VehicleResponse;
import com.parkease.vehicle.entity.Vehicle;
import com.parkease.vehicle.enums.VehicleType;
import com.parkease.vehicle.exception.*;
import com.parkease.vehicle.repository.VehicleRepository;
import com.parkease.vehicle.service.VehicleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class VehicleServiceImpl implements VehicleService {

    private static final Logger logger =
        LoggerFactory.getLogger(VehicleServiceImpl.class);

    @Autowired
    private VehicleRepository vehicleRepository;

    // ── REGISTER VEHICLE ─────────────────────────────────────────
    @Override
    public VehicleResponse registerVehicle(RegisterVehicleRequest request,
                                            Long ownerId) {
        logger.info("Registering vehicle {} for owner {}",
                request.getLicensePlate(), ownerId);

        // Normalize license plate
        String normalizedPlate = request.getLicensePlate()
                .toUpperCase().trim();

        // Global uniqueness check
        if (vehicleRepository.existsByLicensePlate(normalizedPlate)) {
            throw new DuplicateLicensePlateException(
                "License plate '" + normalizedPlate
                + "' is already registered on the platform.");
        }

        Vehicle vehicle = Vehicle.builder()
                .ownerId(ownerId)
                .licensePlate(normalizedPlate)
                .make(request.getMake())
                .model(request.getModel())
                .color(request.getColor())
                .year(request.getYear())
                .vehicleType(request.getVehicleType())
                .isEV(request.getIsEV() != null && request.getIsEV())
                .isActive(true)
                .registrationExpiry(request.getRegistrationExpiry())
                .insuranceNumber(request.getInsuranceNumber())
                .insuranceExpiry(request.getInsuranceExpiry())
                .build();

        Vehicle saved = vehicleRepository.save(vehicle);
        logger.info("Vehicle registered with id: {}", saved.getId());
        return mapToResponse(saved);
    }

    // ── GET VEHICLE BY ID ─────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public VehicleResponse getVehicleById(Long vehicleId, Long userId) {
        Vehicle vehicle = findVehicleOrThrow(vehicleId);
        validateOwnership(vehicle, userId);
        return mapToResponse(vehicle);
    }

    // ── GET VEHICLE BY PLATE ──────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public VehicleResponse getVehicleByPlate(String licensePlate, Long userId) {
        String normalized = licensePlate.toUpperCase().trim();
        Vehicle vehicle = vehicleRepository
                .findByLicensePlateAndIsActiveTrue(normalized)
                .orElseThrow(() -> new VehicleNotFoundException(
                    "No active vehicle found with plate: " + normalized));
        
        validateOwnership(vehicle, userId);
        return mapToResponse(vehicle);
    }

    // ── GET ALL VEHICLES BY OWNER ─────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<VehicleResponse> getVehiclesByOwner(Long ownerId) {
        return vehicleRepository.findByOwnerId(ownerId)
                .stream().map(this::mapToResponse).toList();
    }

    // ── GET ACTIVE VEHICLES BY OWNER ──────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<VehicleResponse> getActiveVehiclesByOwner(Long ownerId) {
        return vehicleRepository.findByOwnerIdAndIsActiveTrue(ownerId)
                .stream().map(this::mapToResponse).toList();
    }

    // ── UPDATE VEHICLE ────────────────────────────────────────────
    @Override
    public VehicleResponse updateVehicle(Long vehicleId,
                                          UpdateVehicleRequest request,
                                          Long ownerId) {
        logger.info("Updating vehicle {} for owner {}", vehicleId, ownerId);

        Vehicle vehicle = findVehicleOrThrow(vehicleId);
        validateOwnership(vehicle, ownerId);

        if (request.getMake()               != null) vehicle.setMake(request.getMake());
        if (request.getModel()              != null) vehicle.setModel(request.getModel());
        if (request.getColor()              != null) vehicle.setColor(request.getColor());
        if (request.getYear()               != null) vehicle.setYear(request.getYear());
        if (request.getVehicleType()        != null) vehicle.setVehicleType(request.getVehicleType());
        if (request.getIsEV()               != null) vehicle.setIsEV(request.getIsEV());
        if (request.getRegistrationExpiry() != null) vehicle.setRegistrationExpiry(request.getRegistrationExpiry());
        if (request.getInsuranceNumber()    != null) vehicle.setInsuranceNumber(request.getInsuranceNumber());
        if (request.getInsuranceExpiry()    != null) vehicle.setInsuranceExpiry(request.getInsuranceExpiry());

        return mapToResponse(vehicleRepository.save(vehicle));
    }

    // ── DELETE VEHICLE (Soft Delete) ──────────────────────────────
    @Override
    public void deleteVehicle(Long vehicleId, Long ownerId) {
        logger.info("Soft deleting vehicle {} for owner {}",
                vehicleId, ownerId);

        Vehicle vehicle = findVehicleOrThrow(vehicleId);
        validateOwnership(vehicle, ownerId);

        // Soft delete preserves booking history
        vehicle.setIsActive(false);
        vehicleRepository.save(vehicle);
        logger.info("Vehicle {} soft-deleted", vehicleId);
    }

    // ── MARK AS EV ────────────────────────────────────────────────
    @Override
    public VehicleResponse markAsEV(Long vehicleId, Long ownerId) {
        Vehicle vehicle = findVehicleOrThrow(vehicleId);
        validateOwnership(vehicle, ownerId);

        vehicle.setIsEV(true);
        Vehicle saved = vehicleRepository.save(vehicle);
        logger.info("Vehicle {} marked as EV", vehicleId);
        return mapToResponse(saved);
    }

    // ── COUNT VEHICLES BY OWNER ───────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public Long countVehiclesByOwner(Long ownerId) {
        return vehicleRepository.countByOwnerIdAndIsActiveTrue(ownerId);
    }

    // ── GET ALL VEHICLES (Admin) ──────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<VehicleResponse> getAllVehicles() {
        return vehicleRepository.findAll()
                .stream().map(this::mapToResponse).toList();
    }

    // ── GET BY TYPE ───────────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<VehicleResponse> getVehiclesByType(VehicleType vehicleType) {
        return vehicleRepository.findByVehicleType(vehicleType)
                .stream().map(this::mapToResponse).toList();
    }

    // ── GET ALL EV VEHICLES ───────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<VehicleResponse> getAllEVVehicles() {
        return vehicleRepository.findByIsEVTrue()
                .stream().map(this::mapToResponse).toList();
    }

    // ── GET VEHICLE TYPE (Internal) ───────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public String getVehicleType(Long vehicleId) {
        return findVehicleOrThrow(vehicleId).getVehicleType().name();
    }

    // ── IS EV VEHICLE (Internal) ──────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public Boolean isEVVehicle(Long vehicleId) {
        return findVehicleOrThrow(vehicleId).getIsEV();
    }

    // ── PRIVATE HELPERS ───────────────────────────────────────────

    private Vehicle findVehicleOrThrow(Long vehicleId) {
        return vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(
                    "Vehicle not found with id: " + vehicleId));
    }

    private void validateOwnership(Vehicle vehicle, Long ownerId) {
        if (!vehicle.getOwnerId().equals(ownerId)) {
            throw new UnauthorizedVehicleAccessException(
                "You are not authorized to modify this vehicle");
        }
    }

    private VehicleResponse mapToResponse(Vehicle vehicle) {
        return VehicleResponse.builder()
                .id(vehicle.getId())
                .ownerId(vehicle.getOwnerId())
                .licensePlate(vehicle.getLicensePlate())
                .make(vehicle.getMake())
                .model(vehicle.getModel())
                .color(vehicle.getColor())
                .year(vehicle.getYear())
                .vehicleType(vehicle.getVehicleType())
                .isEV(vehicle.getIsEV())
                .isActive(vehicle.getIsActive())
                .registrationExpiry(vehicle.getRegistrationExpiry())
                .insuranceNumber(vehicle.getInsuranceNumber())
                .insuranceExpiry(vehicle.getInsuranceExpiry())
                .createdAt(vehicle.getCreatedAt())
                .updatedAt(vehicle.getUpdatedAt())
                .build();
    }
}