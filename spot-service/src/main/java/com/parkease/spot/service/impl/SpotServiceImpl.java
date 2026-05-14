package com.parkease.spot.service.impl;

import com.parkease.spot.dto.request.*;
import com.parkease.spot.dto.response.SpotResponse;
import com.parkease.spot.entity.ParkingSpot;
import com.parkease.spot.enums.SpotStatus;
import com.parkease.spot.enums.SpotType;
import com.parkease.spot.enums.VehicleType;
import com.parkease.spot.exception.*;
import com.parkease.spot.repository.SpotRepository;
import com.parkease.spot.service.SpotService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class SpotServiceImpl implements SpotService {

    private static final Logger logger =
        LoggerFactory.getLogger(SpotServiceImpl.class);

    @Autowired
    private SpotRepository spotRepository;

    // ── CREATE SINGLE SPOT ────────────────────────────────────────
    @Override
    public SpotResponse createSpot(CreateSpotRequest request) {
        logger.info("Creating spot {} in lot {}", request.getSpotNumber(),
                request.getLotId());

        validateNoDuplicateSpotNumber(request.getLotId(), request.getSpotNumber());

        ParkingSpot spot = ParkingSpot.builder()
                .lotId(request.getLotId())
                .spotNumber(request.getSpotNumber())
                .floor(request.getFloor() != null ? request.getFloor() : 0)
                .spotType(request.getSpotType())
                .vehicleType(request.getVehicleType())
                .pricePerHour(request.getPricePerHour())
                .isEVCharging(request.getIsEVCharging() != null
                    && request.getIsEVCharging())
                .isHandicapped(request.getIsHandicapped() != null
                    && request.getIsHandicapped())
                .status(SpotStatus.AVAILABLE)
                .build();

        return mapToResponse(spotRepository.save(spot));
    }

    // ── CREATE BULK SPOTS ─────────────────────────────────────────
    @Override
    public List<SpotResponse> createBulkSpots(BulkCreateSpotRequest request) {
        logger.info("Bulk creating spots in lot {}", request.getLotId());

        List<String> spotNumbers = resolveSpotNumbers(request);

        if (spotNumbers.isEmpty()) {
            throw new IllegalArgumentException(
                "Provide either spotNumbers list or prefix + startNumber + count");
        }

        List<ParkingSpot> spotsToSave = new ArrayList<>();

        for (String spotNumber : spotNumbers) {
            // Skip duplicates gracefully in bulk mode
            if (spotRepository.existsByLotIdAndSpotNumber(
                    request.getLotId(), spotNumber)) {
                logger.warn("Skipping duplicate spot number: {} in lot {}",
                        spotNumber, request.getLotId());
                continue;
            }

            spotsToSave.add(ParkingSpot.builder()
                    .lotId(request.getLotId())
                    .spotNumber(spotNumber)
                    .floor(request.getFloor() != null ? request.getFloor() : 0)
                    .spotType(request.getSpotType())
                    .vehicleType(request.getVehicleType())
                    .pricePerHour(request.getPricePerHour())
                    .isEVCharging(Boolean.TRUE.equals(request.getIsEVCharging()))
                    .isHandicapped(Boolean.TRUE.equals(request.getIsHandicapped()))
                    .status(SpotStatus.AVAILABLE)
                    .build());
        }

        List<ParkingSpot> saved = spotRepository.saveAll(spotsToSave);
        logger.info("Bulk created {} spots in lot {}", saved.size(), request.getLotId());

        return saved.stream().map(this::mapToResponse).toList();
    }

    // ── GET SPOT BY ID ────────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public SpotResponse getSpotById(Long spotId) {
        return mapToResponse(findSpotOrThrow(spotId));
    }

    // ── GET ALL SPOTS IN LOT ──────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<SpotResponse> getSpotsByLot(Long lotId) {
        return spotRepository.findByLotId(lotId)
                .stream().map(this::mapToResponse).toList();
    }

    // ── GET AVAILABLE SPOTS ───────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<SpotResponse> getAvailableSpots(Long lotId) {
        return spotRepository.findByLotIdAndStatus(lotId, SpotStatus.AVAILABLE)
                .stream().map(this::mapToResponse).toList();
    }

    // ── GET SPOTS BY TYPE ─────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<SpotResponse> getSpotsByType(Long lotId, SpotType spotType) {
        return spotRepository.findByLotIdAndSpotType(lotId, spotType)
                .stream().map(this::mapToResponse).toList();
    }

    // ── GET SPOTS BY VEHICLE TYPE ─────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<SpotResponse> getSpotsByVehicleType(Long lotId,
                                                      VehicleType vehicleType) {
        return spotRepository.findByLotIdAndVehicleType(lotId, vehicleType)
                .stream().map(this::mapToResponse).toList();
    }

    // ── GET EV SPOTS ──────────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<SpotResponse> getEVSpots(Long lotId) {
        return spotRepository.findByLotIdAndIsEVChargingTrue(lotId)
                .stream().map(this::mapToResponse).toList();
    }

    // ── GET HANDICAPPED SPOTS ─────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<SpotResponse> getHandicappedSpots(Long lotId) {
        return spotRepository.findByLotIdAndIsHandicappedTrue(lotId)
                .stream().map(this::mapToResponse).toList();
    }

    // ── GET SPOTS BY FLOOR ────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<SpotResponse> getSpotsByFloor(Long lotId, Integer floor) {
        return spotRepository.findByLotIdAndFloor(lotId, floor)
                .stream().map(this::mapToResponse).toList();
    }

    // ── FILTER SPOTS ──────────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<SpotResponse> filterSpots(Long lotId,
                                           SpotStatus status,
                                           SpotType spotType,
                                           VehicleType vehicleType,
                                           Boolean isEV,
                                           Boolean isHandicapped) {
        return spotRepository
                .findByFilters(lotId, status, spotType,
                               vehicleType, isEV, isHandicapped)
                .stream().map(this::mapToResponse).toList();
    }

    // ── UPDATE SPOT ───────────────────────────────────────────────
    @Override
    public SpotResponse updateSpot(Long spotId, UpdateSpotRequest request) {
        logger.info("Updating spot: {}", spotId);

        ParkingSpot spot = findSpotOrThrow(spotId);

        // Validate new spot number for uniqueness if changed
        if (request.getSpotNumber() != null
                && !request.getSpotNumber().equals(spot.getSpotNumber())) {
            validateNoDuplicateSpotNumber(spot.getLotId(), request.getSpotNumber());
            spot.setSpotNumber(request.getSpotNumber());
        }

        if (request.getFloor()        != null) spot.setFloor(request.getFloor());
        if (request.getSpotType()     != null) spot.setSpotType(request.getSpotType());
        if (request.getVehicleType()  != null) spot.setVehicleType(request.getVehicleType());
        if (request.getPricePerHour() != null) spot.setPricePerHour(request.getPricePerHour());
        if (request.getIsEVCharging() != null) spot.setIsEVCharging(request.getIsEVCharging());
        if (request.getIsHandicapped()!= null) spot.setIsHandicapped(request.getIsHandicapped());

        return mapToResponse(spotRepository.save(spot));
    }

    // ── DELETE SPOT ───────────────────────────────────────────────
    @Override
    public void deleteSpot(Long spotId) {
        ParkingSpot spot = findSpotOrThrow(spotId);

        // Cannot delete an occupied or reserved spot
        if (spot.getStatus() == SpotStatus.OCCUPIED
                || spot.getStatus() == SpotStatus.RESERVED) {
            throw new SpotNotAvailableException(
                "Cannot delete a spot that is currently " + spot.getStatus());
        }

        spotRepository.delete(spot);
        logger.info("Spot {} deleted", spotId);
    }

    // ── COUNT AVAILABLE ───────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public Long countAvailableSpots(Long lotId) {
        return spotRepository.countByLotIdAndStatus(lotId, SpotStatus.AVAILABLE);
    }

    // ── COUNT TOTAL ───────────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public Long countTotalSpots(Long lotId) {
        return spotRepository.countByLotId(lotId);
    }

    // ── RESERVE SPOT ──────────────────────────────────────────────
    // AVAILABLE → RESERVED
    // Called by booking-service when a booking is created
    @Override
    public SpotResponse reserveSpot(Long spotId, Long bookingId) {
        logger.info("Reserving spot {} for booking {}", spotId, bookingId);

        ParkingSpot spot = findSpotOrThrow(spotId);

        // Atomic status transition to prevent race conditions
        int updated = spotRepository.transitionStatus(
            spotId,
            List.of(SpotStatus.AVAILABLE), // must be available
            SpotStatus.RESERVED,
            bookingId
        );

        if (updated == 0) {
            throw new SpotNotAvailableException(
                "Spot " + spotId + " is not available for reservation. Status: " + spot.getStatus());
        }

        logger.info("Spot {} RESERVED for booking {}", spotId, bookingId);
        return mapToResponse(findSpotOrThrow(spotId));
    }

    // ── OCCUPY SPOT ───────────────────────────────────────────────
    // RESERVED → OCCUPIED
    // Called by booking-service when driver checks in
    @Override
    public SpotResponse occupySpot(Long spotId, Long bookingId) {
        logger.info("Occupying spot {} for booking {}", spotId, bookingId);

        // Allow occupation from RESERVED (normal) or AVAILABLE (walk-in)
        int updated = spotRepository.transitionStatus(
            spotId,
            List.of(SpotStatus.RESERVED, SpotStatus.AVAILABLE),
            SpotStatus.OCCUPIED,
            bookingId
        );

        if (updated == 0) {
            throw new SpotNotAvailableException(
                "Spot " + spotId + " cannot be occupied. It must be either RESERVED or AVAILABLE.");
        }

        logger.info("Spot {} OCCUPIED by booking {}", spotId, bookingId);
        return mapToResponse(findSpotOrThrow(spotId));
    }

    // ── RELEASE SPOT ──────────────────────────────────────────────
    // RESERVED / OCCUPIED → AVAILABLE
    // Called by booking-service on checkout or cancellation
    @Override
    public SpotResponse releaseSpot(Long spotId) {
        logger.info("Releasing spot {}", spotId);

        int updated = spotRepository.releaseSpot(spotId);

        if (updated == 0) {
            throw new SpotNotFoundException("Spot not found: " + spotId);
        }

        logger.info("Spot {} released to AVAILABLE", spotId);
        return mapToResponse(findSpotOrThrow(spotId));
    }

    // ── SET MAINTENANCE ───────────────────────────────────────────
    // AVAILABLE → MAINTENANCE (manager action)
    @Override
    public SpotResponse setMaintenance(Long spotId) {
        ParkingSpot spot = findSpotOrThrow(spotId);

        if (spot.getStatus() == SpotStatus.OCCUPIED
                || spot.getStatus() == SpotStatus.RESERVED) {
            throw new SpotNotAvailableException(
                "Cannot set maintenance on an active spot");
        }

        spot.setStatus(SpotStatus.MAINTENANCE);
        spot.setCurrentBookingId(null);
        logger.info("Spot {} set to MAINTENANCE", spotId);
        return mapToResponse(spotRepository.save(spot));
    }

    // ── PRIVATE HELPERS ───────────────────────────────────────────

    private ParkingSpot findSpotOrThrow(Long spotId) {
        return spotRepository.findById(spotId)
                .orElseThrow(() -> new SpotNotFoundException(
                    "Spot not found with id: " + spotId));
    }

    private void validateNoDuplicateSpotNumber(Long lotId, String spotNumber) {
        if (spotRepository.existsByLotIdAndSpotNumber(lotId, spotNumber)) {
            throw new DuplicateSpotNumberException(
                "Spot number '" + spotNumber + "' already exists in lot " + lotId);
        }
    }

    /**
     * Resolves spot numbers from BulkCreateSpotRequest.
     * Supports both explicit list and auto-generated prefix + range.
     */
    private List<String> resolveSpotNumbers(BulkCreateSpotRequest request) {
        // Option B: Explicit list provided
        if (request.getSpotNumbers() != null && !request.getSpotNumbers().isEmpty()) {
            return request.getSpotNumbers();
        }

        // Option A: Auto-generate from prefix + startNumber + count
        if (request.getSpotPrefix() != null
                && request.getStartNumber() != null
                && request.getCount() != null) {
            List<String> numbers = new ArrayList<>();
            for (int i = 0; i < request.getCount(); i++) {
                numbers.add(request.getSpotPrefix()
                    + (request.getStartNumber() + i));
            }
            return numbers;
        }

        return List.of();
    }

    private SpotResponse mapToResponse(ParkingSpot spot) {
        return SpotResponse.builder()
                .id(spot.getId())
                .lotId(spot.getLotId())
                .spotNumber(spot.getSpotNumber())
                .floor(spot.getFloor())
                .spotType(spot.getSpotType())
                .vehicleType(spot.getVehicleType())
                .status(spot.getStatus())
                .isEVCharging(spot.getIsEVCharging())
                .isHandicapped(spot.getIsHandicapped())
                .pricePerHour(spot.getPricePerHour())
                .currentBookingId(spot.getCurrentBookingId())
                .createdAt(spot.getCreatedAt())
                .updatedAt(spot.getUpdatedAt())
                .build();
    }
}