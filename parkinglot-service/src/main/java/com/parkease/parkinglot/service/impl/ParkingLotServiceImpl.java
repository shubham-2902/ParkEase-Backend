package com.parkease.parkinglot.service.impl;

import com.parkease.parkinglot.dto.request.*;
import com.parkease.parkinglot.dto.response.ParkingLotResponse;
import com.parkease.parkinglot.entity.ParkingLot;
import com.parkease.parkinglot.enums.LotStatus;
import com.parkease.parkinglot.exception.*;
import com.parkease.parkinglot.repository.ParkingLotRepository;
import com.parkease.parkinglot.service.ParkingLotService;
import com.parkease.parkinglot.util.HaversineUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ParkingLotServiceImpl implements ParkingLotService {

    private static final Logger logger =
        LoggerFactory.getLogger(ParkingLotServiceImpl.class);

    @Autowired private ParkingLotRepository lotRepository;
    @Autowired private HaversineUtil         haversineUtil;

    @Value("${app.geo.default-radius-km:10.0}")
    private double defaultRadiusKm;

    // ── CREATE LOT ────────────────────────────────────────────────
    @Override
    public ParkingLotResponse createLot(CreateParkingLotRequest request,
                                         Long managerId) {
        logger.info("Manager {} creating new lot: {}", managerId, request.getName());

        // Validate GPS coordinates
        if (!haversineUtil.isValidCoordinate(
                request.getLatitude(), request.getLongitude())) {
            throw new IllegalArgumentException("Invalid GPS coordinates provided");
        }

        ParkingLot lot = ParkingLot.builder()
                .name(request.getName())
                .address(request.getAddress())
                .city(request.getCity())
                .state(request.getState())
                .pincode(request.getPincode())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .totalSpots(request.getTotalSpots())
                .availableSpots(request.getTotalSpots()) // Initially all spots available
                .managerId(managerId)
                .isOpen(true)
                .openTime(request.getOpenTime())
                .closeTime(request.getCloseTime())
                .imageUrl(request.getImageUrl())
                .description(request.getDescription())
                .pricePerHour(request.getPricePerHour())
                .status(LotStatus.PENDING)  // Always starts as PENDING
                .build();

        ParkingLot saved = lotRepository.save(lot);
        logger.info("Lot created with id: {}, status: PENDING (awaiting admin approval)",
                saved.getId());

        return mapToResponse(saved, null);
    }

    // ── UPDATE LOT ────────────────────────────────────────────────
    @Override
    public ParkingLotResponse updateLot(Long lotId,
                                         UpdateParkingLotRequest request,
                                         Long managerId) {
        logger.info("Manager {} updating lot: {}", managerId, lotId);

        ParkingLot lot = findLotOrThrow(lotId);

        // Only the owning manager can update
        if (!lot.getManagerId().equals(managerId)) {
            throw new UnauthorizedAccessException(
                "You are not authorized to update this lot");
        }

        if (request.getName()         != null) lot.setName(request.getName());
        if (request.getAddress()      != null) lot.setAddress(request.getAddress());
        if (request.getCity()         != null) lot.setCity(request.getCity());
        if (request.getState()        != null) lot.setState(request.getState());
        if (request.getPincode()      != null) lot.setPincode(request.getPincode());
        if (request.getPricePerHour() != null) lot.setPricePerHour(request.getPricePerHour());
        if (request.getOpenTime()     != null) lot.setOpenTime(request.getOpenTime());
        if (request.getCloseTime()    != null) lot.setCloseTime(request.getCloseTime());
        if (request.getImageUrl()     != null) lot.setImageUrl(request.getImageUrl());
        if (request.getDescription()  != null) lot.setDescription(request.getDescription());

        // Handle spot capacity updates
        if (request.getTotalSpots() != null) {
            int oldTotal = (lot.getTotalSpots() != null) ? lot.getTotalSpots() : 0;
            int newTotal = request.getTotalSpots();
            int diff = newTotal - oldTotal;
            
            // Adjust available spots by the same difference
            int currentAvailable = (lot.getAvailableSpots() != null) ? lot.getAvailableSpots() : 0;
            int newAvailable = currentAvailable + diff;
            
            if (newAvailable < 0) {
                throw new IllegalArgumentException(
                    "Cannot reduce total spots below current occupancy");
            }
            lot.setTotalSpots(newTotal);
            lot.setAvailableSpots(newAvailable);
        }

        // Validate new coordinates if provided
        if (request.getLatitude() != null && request.getLongitude() != null) {
            if (!haversineUtil.isValidCoordinate(
                    request.getLatitude(), request.getLongitude())) {
                throw new IllegalArgumentException("Invalid GPS coordinates");
            }
            lot.setLatitude(request.getLatitude());
            lot.setLongitude(request.getLongitude());
        }

        return mapToResponse(lotRepository.save(lot), null);
    }

    // ── DELETE LOT ────────────────────────────────────────────────
    @Override
    public void deleteLot(Long lotId, Long managerId) {
        ParkingLot lot = findLotOrThrow(lotId);

        if (!lot.getManagerId().equals(managerId)) {
            throw new UnauthorizedAccessException(
                "You are not authorized to delete this lot");
        }

        lotRepository.delete(lot);
        logger.info("Lot {} deleted by manager {}", lotId, managerId);
    }

    // ── TOGGLE OPEN/CLOSED ────────────────────────────────────────
    @Override
    public ParkingLotResponse toggleOpen(Long lotId, Long managerId) {
        ParkingLot lot = findLotOrThrow(lotId);

        if (!lot.getManagerId().equals(managerId)) {
            throw new UnauthorizedAccessException(
                "You are not authorized to toggle this lot");
        }

        // Lot must be approved before it can be opened
        if (lot.getStatus() != LotStatus.APPROVED) {
            throw new ParkingLotNotApprovedException(
                "Lot must be approved before it can be opened to public");
        }

        lot.setIsOpen(!lot.getIsOpen());
        ParkingLot saved = lotRepository.save(lot);
        logger.info("Lot {} toggled to isOpen={} by manager {}",
                lotId, saved.getIsOpen(), managerId);

        return mapToResponse(saved, null);
    }

    // ── GET BY MANAGER ────────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<ParkingLotResponse> getLotsByManager(Long managerId) {
        return lotRepository.findByManagerId(managerId)
                .stream()
                .map(lot -> mapToResponse(lot, null))
                .toList();
    }

    // ── GET BY ID ─────────────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public ParkingLotResponse getLotById(Long lotId) {
        return mapToResponse(findLotOrThrow(lotId), null);
    }

    // ── GET BY CITY ───────────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<ParkingLotResponse> getLotsByCity(String city) {
        logger.info("Searching lots in city: {}", city);
        return lotRepository
                .findByCityIgnoreCaseAndStatus(city, LotStatus.APPROVED)
                .stream()
                .map(lot -> mapToResponse(lot, null))
                .toList();
    }

    // ── NEARBY LOTS (Haversine) ───────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<ParkingLotResponse> getNearbyLots(double latitude,
                                                   double longitude,
                                                   double radiusKm) {
        logger.info("Searching nearby lots: lat={}, lon={}, radius={}km",
                latitude, longitude, radiusKm);

        if (!haversineUtil.isValidCoordinate(latitude, longitude)) {
            throw new IllegalArgumentException("Invalid GPS coordinates provided");
        }

        double searchRadius = radiusKm > 0 ? radiusKm : defaultRadiusKm;

        // DB does the heavy Haversine query, then we add computed distance
        return lotRepository.findNearbyLots(latitude, longitude, searchRadius)
                .stream()
                .map(lot -> {
                    // Compute exact distance for display in response
                    double distance = haversineUtil.calculateDistance(
                        latitude, longitude,
                        lot.getLatitude(), lot.getLongitude()
                    );
                    return mapToResponse(lot, Math.round(distance * 100.0) / 100.0);
                })
                .toList();
    }

    // ── SEARCH BY KEYWORD ─────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<ParkingLotResponse> searchLots(String keyword) {
        logger.info("Searching lots with keyword: {}", keyword);
        return lotRepository.searchByKeyword(keyword)
                .stream()
                .map(lot -> mapToResponse(lot, null))
                .toList();
    }

    // ── GET ALL APPROVED ──────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<ParkingLotResponse> getAllApprovedLots() {
        return lotRepository.findByIsOpenTrueAndStatus(LotStatus.APPROVED)
                .stream()
                .map(lot -> mapToResponse(lot, null))
                .toList();
    }

    // ── ADMIN: APPROVE LOT ────────────────────────────────────────
    @Override
    public ParkingLotResponse approveLot(Long lotId, String adminNote) {
        ParkingLot lot = findLotOrThrow(lotId);
        lot.setStatus(LotStatus.APPROVED);
        lot.setRejectionReason(null);
        ParkingLot saved = lotRepository.save(lot);
        logger.info("Lot {} APPROVED by admin", lotId);
        return mapToResponse(saved, null);
    }

    // ── ADMIN: REJECT LOT ─────────────────────────────────────────
    @Override
    public ParkingLotResponse rejectLot(Long lotId, String reason) {
        ParkingLot lot = findLotOrThrow(lotId);
        lot.setStatus(LotStatus.REJECTED);
        lot.setRejectionReason(reason);
        lot.setIsOpen(false);
        ParkingLot saved = lotRepository.save(lot);
        logger.info("Lot {} REJECTED by admin. Reason: {}", lotId, reason);
        return mapToResponse(saved, null);
    }

    // ── ADMIN: SUSPEND LOT ────────────────────────────────────────
    @Override
    public ParkingLotResponse suspendLot(Long lotId) {
        ParkingLot lot = findLotOrThrow(lotId);
        lot.setStatus(LotStatus.SUSPENDED);
        lot.setIsOpen(false);
        ParkingLot saved = lotRepository.save(lot);
        logger.info("Lot {} SUSPENDED by admin", lotId);
        return mapToResponse(saved, null);
    }

    // ── ADMIN: GET BY STATUS ──────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<ParkingLotResponse> getLotsByStatus(LotStatus status) {
        return lotRepository.findByStatus(status)
                .stream()
                .map(lot -> mapToResponse(lot, null))
                .toList();
    }

    // ── ADMIN: GET ALL LOTS ───────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<ParkingLotResponse> getAllLots() {
        return lotRepository.findAll()
                .stream()
                .map(lot -> mapToResponse(lot, null))
                .toList();
    }

    // ── INTERNAL: DECREMENT AVAILABLE SPOTS ──────────────────────
    // Called by booking-service via Feign when a spot is reserved
    @Override
    public void decrementAvailableSpots(Long lotId) {
        int updated = lotRepository.decrementAvailableSpots(lotId);
        if (updated == 0) {
            logger.warn("Could not decrement spots for lot {} — already at 0", lotId);
            throw new IllegalStateException("No available spots in lot: " + lotId);
        }
        logger.debug("Decremented available spots for lot {}", lotId);
    }

    // ── INTERNAL: INCREMENT AVAILABLE SPOTS ──────────────────────
    // Called by booking-service via Feign on checkout/cancellation
    @Override
    public void incrementAvailableSpots(Long lotId) {
        int updated = lotRepository.incrementAvailableSpots(lotId);
        if (updated == 0) {
            logger.warn("Could not increment spots for lot {} — already at max", lotId);
        }
        logger.debug("Incremented available spots for lot {}", lotId);
    }

    // ── PRIVATE HELPERS ───────────────────────────────────────────

    private ParkingLot findLotOrThrow(Long lotId) {
        return lotRepository.findById(lotId)
                .orElseThrow(() -> new ParkingLotNotFoundException(
                    "Parking lot not found with id: " + lotId
                ));
    }

    private ParkingLotResponse mapToResponse(ParkingLot lot, Double distanceKm) {
        return ParkingLotResponse.builder()
                .id(lot.getId())
                .name(lot.getName())
                .address(lot.getAddress())
                .city(lot.getCity())
                .state(lot.getState())
                .pincode(lot.getPincode())
                .latitude(lot.getLatitude())
                .longitude(lot.getLongitude())
                .totalSpots(lot.getTotalSpots())
                .availableSpots(lot.getAvailableSpots())
                .managerId(lot.getManagerId())
                .isOpen(lot.getIsOpen())
                .openTime(lot.getOpenTime())
                .closeTime(lot.getCloseTime())
                .imageUrl(lot.getImageUrl())
                .description(lot.getDescription())
                .pricePerHour(lot.getPricePerHour())
                .status(lot.getStatus())
                .rejectionReason(lot.getRejectionReason())
                .distanceKm(distanceKm)
                .createdAt(lot.getCreatedAt())
                .updatedAt(lot.getUpdatedAt())
                .build();
    }
}