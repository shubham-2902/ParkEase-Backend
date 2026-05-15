package com.parkease.booking.service.impl;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.parkease.booking.dto.request.CreateBookingRequest;
import com.parkease.booking.dto.request.ExtendBookingRequest;
import com.parkease.booking.dto.response.BookingResponse;
import com.parkease.booking.entity.Booking;
import com.parkease.booking.enums.BookingStatus;
import com.parkease.booking.exception.BookingNotAllowedException;
import com.parkease.booking.exception.BookingNotFoundException;
import com.parkease.booking.feign.client.AuthFeignClient;
import com.parkease.booking.feign.client.ParkingLotFeignClient;
import com.parkease.booking.feign.client.SpotFeignClient;
import com.parkease.booking.feign.client.VehicleFeignClient;
import com.parkease.booking.feign.dto.ParkingLotResponse;
import com.parkease.booking.feign.dto.SpotResponse;
import com.parkease.booking.feign.dto.UserResponse;
import com.parkease.booking.feign.dto.VehicleResponse;
import com.parkease.booking.messaging.BookingEventPublisher;
import com.parkease.booking.repository.BookingRepository;
import com.parkease.booking.service.BookingService;

@Service
@Transactional
public class BookingServiceImpl implements BookingService {

    private static final Logger logger =
        LoggerFactory.getLogger(BookingServiceImpl.class);

    @Autowired private BookingRepository     bookingRepository;
    @Autowired private VehicleFeignClient    vehicleFeignClient;   // vehicle-service
    @Autowired private SpotFeignClient       spotFeignClient;      // spot-service
    @Autowired private ParkingLotFeignClient lotFeignClient;       // parkinglot-service
    @Autowired private AuthFeignClient       authFeignClient;      // auth-service
    @Autowired private BookingEventPublisher eventPublisher;       // RabbitMQ

    @Value("${app.booking.grace-period-minutes:30}")
    private int gracePeriodMinutes;

    // ── CREATE BOOKING ────────────────────────────────────────────
    @Override
    public BookingResponse createBooking(CreateBookingRequest request,
                                          Long userId) {
        logger.info("Creating booking for user {} vehicle {} spot {}",
                userId, request.getVehicleId(), request.getSpotId());

        // ── STEP 1: Validate time window ──────────────────────────
        // For Walk-ins, set start time to now to avoid "past time" validation errors
        if (request.getBookingType() == com.parkease.booking.enums.BookingType.WALK_IN) {
            request.setStartTime(LocalDateTime.now().withSecond(0).withNano(0));
            // Ensure end time is also adjusted if needed, though usually frontend handles duration
        }

        validateTimeWindow(request.getStartTime(), request.getEndTime());

        // ── STEP 2: Validate vehicle via vehicle-service (Feign) ──
        // booking-service depends on vehicle-service here
        VehicleResponse vehicle;
        try {
            vehicle = vehicleFeignClient
                    .getVehicleById(request.getVehicleId());
        } catch (Exception e) {
            throw new BookingNotAllowedException(
                "Could not validate vehicle. " +
                "Please ensure your vehicle is registered. " +
                "Error: " + e.getMessage());
        }

        // Vehicle must belong to the requesting driver
        if (!vehicle.getOwnerId().equals(userId)) {
            throw new BookingNotAllowedException(
                "Vehicle " + request.getVehicleId()
                + " does not belong to you.");
        }

        // Vehicle must be active (not soft-deleted)
        if (!vehicle.getIsActive()) {
            throw new BookingNotAllowedException(
                "Vehicle is deactivated. " +
                "Please register an active vehicle.");
        }

        logger.info("Vehicle {} ({}) validated for driver {}",
            vehicle.getLicensePlate(), vehicle.getVehicleType(), userId);

        // ── STEP 3: Check for double booking ──────────────────────
        Long overlapping = bookingRepository.countOverlappingBookings(
            request.getSpotId(),
            request.getStartTime(),
            request.getEndTime()
        );
        if (overlapping > 0) {
            throw new BookingNotAllowedException(
                "Spot " + request.getSpotId()
                + " is already booked for the requested time window.");
        }

        // ── STEP 4: Get spot details via spot-service (Feign) ─────
        SpotResponse spot;
        try {
            spot = spotFeignClient.getSpotById(request.getSpotId());
        } catch (Exception e) {
            throw new BookingNotAllowedException(
                "Could not fetch spot details: " + e.getMessage());
        }

        // ── NEW: Vehicle Compatibility Check ────────────────────────
        if (!vehicle.getVehicleType().equals(spot.getVehicleType())) {
            throw new BookingNotAllowedException(
                String.format("Vehicle type mismatch: Your %s cannot be parked in a %s spot",
                    vehicle.getVehicleType(), spot.getVehicleType())
            );
        }

        // ── NEW: Smart Lot Operating Hours Check ────────────────────
        try {
            ParkingLotResponse lot = lotFeignClient.getLotById(request.getLotId());
            if (lot.getOpenTime() != null && lot.getCloseTime() != null) {
                LocalTime openTime  = lot.getOpenTime();
                LocalTime closeTime = lot.getCloseTime();
                LocalTime arrival   = request.getStartTime().toLocalTime();
                LocalTime departure = request.getEndTime().toLocalTime();

                // Validation Rule: Arrival and Departure MUST be within open hours.
                // Car can stay overnight for multi-day bookings.
                if (arrival.isBefore(openTime) || arrival.isAfter(closeTime)) {
                    throw new BookingNotAllowedException("Arrival time (" + arrival + ") is outside operating hours: " + openTime + " - " + closeTime);
                }
                if (departure.isBefore(openTime) || departure.isAfter(closeTime)) {
                    throw new BookingNotAllowedException("Departure time (" + departure + ") is outside operating hours: " + openTime + " - " + closeTime);
                }
            }
        } catch (BookingNotAllowedException be) {
            throw be;
        } catch (Exception e) {
            logger.warn("Operating hours check bypassed due to error: {}", e.getMessage());
        }

        // ── STEP 5: Calculate estimated fare ──────────────────────
        double estimatedFare = computeFare(
            request.getStartTime(),
            request.getEndTime(),
            spot.getPricePerHour()
        );

        // ── STEP 6: Save booking ───────────────────────────────────
        boolean isWalkIn = request.getBookingType() == com.parkease.booking.enums.BookingType.WALK_IN;
        
        Booking booking = Booking.builder()
                .userId(userId)
                .vehicleId(vehicle.getId())
                .lotId(request.getLotId())
                .spotId(request.getSpotId())
                .vehiclePlate(vehicle.getLicensePlate())
                .vehicleType(vehicle.getVehicleType())
                .bookingType(request.getBookingType())
                .status(isWalkIn ? BookingStatus.ACTIVE : BookingStatus.RESERVED)
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .checkInTime(isWalkIn ? request.getStartTime() : null)
                .pricePerHour(spot.getPricePerHour())
                .estimatedFare(estimatedFare)
                .depositAmount(0.0)
                .notes(request.getNotes())
                .build();
 
        Booking saved = bookingRepository.save(booking);
 
        // ── STEP 7: Occupy spot ONLY if it's a Walk-In (Physical Lock) ──
        // Future pre-bookings do NOT physically lock the spot anymore.
        try {
            if (isWalkIn) {
                spotFeignClient.occupySpot(request.getSpotId(), saved.getId());
            }
            // For PRE_BOOKING, we don't call spotFeignClient.reserveSpot() here.
            // The spot stays AVAILABLE in the spot-service, but is "Time-Locked" in booking-service.
        } catch (Exception e) {
            // Rollback booking if spot action fails
            bookingRepository.delete(saved);
            throw new BookingNotAllowedException(
                "Failed to update spot status: " + e.getMessage());
        }

        // ── STEP 8: Decrement available spots in lot (Feign) ──────
        try {
            lotFeignClient.decrementAvailableSpots(request.getLotId());
        } catch (Exception e) {
            logger.warn("Failed to decrement lot spots (non-critical): {}",
                e.getMessage());
        }

        // ── STEP 9: Publish BOOKING_CREATED to RabbitMQ ───────────
        // → notification-service sends confirmation
        // → analytics-service logs booking
        UserResponse user = getUserInfo(userId);
        eventPublisher.publishBookingEvent(saved, "BOOKING_CREATED", user.getEmail(), user.getPhone());

        logger.info("Booking {} created successfully", saved.getId());
        return mapToResponse(saved);
    }

    // ── CHECK IN ──────────────────────────────────────────────────
    @Override
    public BookingResponse checkIn(Long bookingId, Long userId) {
        logger.info("Check-in request for booking {}", bookingId);

        Booking booking = findBookingOrThrow(bookingId);
        validateOwnership(booking, userId);

        if (booking.getStatus() != BookingStatus.RESERVED) {
            throw new BookingNotAllowedException(
                "Booking " + bookingId + " is not RESERVED. " +
                "Current status: " + booking.getStatus());
        }

        // RESERVED → ACTIVE
        booking.setStatus(BookingStatus.ACTIVE);
        booking.setCheckInTime(LocalDateTime.now());
        Booking saved = bookingRepository.save(booking);

        // Update spot: RESERVED → OCCUPIED
        try {
            spotFeignClient.occupySpot(booking.getSpotId(), bookingId);
        } catch (Exception e) {
            logger.warn("Failed to occupy spot (non-critical): {}",
                e.getMessage());
        }

        // Publish BOOKING_CHECKED_IN event
        UserResponse user = getUserInfo(userId);
        eventPublisher.publishBookingEvent(saved, "BOOKING_CHECKED_IN", user.getEmail(), user.getPhone());

        logger.info("Booking {} checked in at {}",
            bookingId, saved.getCheckInTime());
        return mapToResponse(saved);
    }

    // ── CHECK OUT ─────────────────────────────────────────────────
    @Override
    public BookingResponse checkOut(Long bookingId, Long userId) {
        logger.info("Check-out request for booking {}", bookingId);

        Booking booking = findBookingOrThrow(bookingId);
        validateOwnership(booking, userId);

        if (booking.getStatus() != BookingStatus.ACTIVE) {
            throw new BookingNotAllowedException(
                "Booking " + bookingId + " is not ACTIVE. " +
                "Current status: " + booking.getStatus());
        }

        // Compute final fare
        LocalDateTime checkOutTime = LocalDateTime.now();
        double totalFare = computeFare(
            booking.getCheckInTime(),
            checkOutTime,
            booking.getPricePerHour()
        );

        // ACTIVE → COMPLETED
        booking.setStatus(BookingStatus.COMPLETED);
        booking.setCheckOutTime(checkOutTime);
        booking.setTotalFare(totalFare);
        Booking saved = bookingRepository.save(booking);

        // Release spot: OCCUPIED → AVAILABLE
        try {
            spotFeignClient.releaseSpot(booking.getSpotId());
        } catch (Exception e) {
            logger.warn("Failed to release spot: {}", e.getMessage());
        }

        // Increment lot available spots
        try {
            lotFeignClient.incrementAvailableSpots(booking.getLotId());
        } catch (Exception e) {
            logger.warn("Failed to increment lot spots: {}",
                e.getMessage());
        }

        // Publish BOOKING_CHECKED_OUT event
        // payment-service consumes this and processes payment
        // This is the correct flow — booking does NOT call payment via Feign
        UserResponse user = getUserInfo(userId);
        eventPublisher.publishBookingEvent(saved, "BOOKING_CHECKED_OUT", user.getEmail(), user.getPhone());

        logger.info("Booking {} checked out. Total fare: ₹{}",
            bookingId, totalFare);
        return mapToResponse(saved);
    }

    // ── CANCEL BOOKING ────────────────────────────────────────────
    @Override
    public BookingResponse cancelBooking(Long bookingId, Long userId) {
        logger.info("Cancel request for booking {}", bookingId);

        Booking booking = findBookingOrThrow(bookingId);
        validateOwnership(booking, userId);

        if (booking.getStatus() == BookingStatus.COMPLETED
                || booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BookingNotAllowedException(
                "Cannot cancel a " + booking.getStatus() + " booking.");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        Booking saved = bookingRepository.save(booking);

        // Release spot
        try {
            spotFeignClient.releaseSpot(booking.getSpotId());
        } catch (Exception e) {
            logger.warn("Failed to release spot on cancel: {}",
                e.getMessage());
        }

        // Increment lot spots
        try {
            lotFeignClient.incrementAvailableSpots(booking.getLotId());
        } catch (Exception e) {
            logger.warn("Failed to increment lot spots on cancel: {}",
                e.getMessage());
        }

        // Publish BOOKING_CANCELLED event
        // payment-service consumes this and processes refund if applicable
        UserResponse user = getUserInfo(userId);
        eventPublisher.publishBookingEvent(saved, "BOOKING_CANCELLED", user.getEmail(), user.getPhone());

        logger.info("Booking {} cancelled", bookingId);
        return mapToResponse(saved);
    }

    // ── EXTEND BOOKING ────────────────────────────────────────────
    @Override
    public BookingResponse extendBooking(Long bookingId,
                                          ExtendBookingRequest request,
                                          Long userId) {
        logger.info("Extend request for booking {}", bookingId);

        Booking booking = findBookingOrThrow(bookingId);
        validateOwnership(booking, userId);

        if (booking.getStatus() != BookingStatus.ACTIVE
                && booking.getStatus() != BookingStatus.RESERVED) {
            throw new BookingNotAllowedException(
                "Cannot extend a " + booking.getStatus() + " booking.");
        }

        if (!request.getNewEndTime().isAfter(booking.getEndTime())) {
            throw new IllegalArgumentException(
                "New end time must be after current end time: "
                    + booking.getEndTime());
        }

        // Check no conflicts in extended window
        Long conflicts = bookingRepository.countOverlappingBookings(
            booking.getSpotId(),
            booking.getEndTime(),
            request.getNewEndTime()
        );
        if (conflicts > 0) {
            throw new BookingNotAllowedException(
                "Spot is already booked in the extended time window.");
        }

        booking.setEndTime(request.getNewEndTime());
        booking.setEstimatedFare(computeFare(
            booking.getStartTime(),
            request.getNewEndTime(),
            booking.getPricePerHour()
        ));

        Booking saved = bookingRepository.save(booking);
        UserResponse user = getUserInfo(userId);
        eventPublisher.publishBookingEvent(saved, "BOOKING_EXTENDED", user.getEmail(), user.getPhone());

        logger.info("Booking {} extended to {}",
            bookingId, request.getNewEndTime());
        return mapToResponse(saved);
    }

    // ── QUERY METHODS ─────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Long bookingId, Long userId) {
        Booking booking = findBookingOrThrow(bookingId);
        validateOwnership(booking, userId);
        return mapToResponse(booking);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getBookingsByUser(Long userId) {
        return bookingRepository.findByUserId(userId)
                .stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getActiveBookingsByUser(Long userId) {
        return bookingRepository
                .findByUserIdAndStatus(userId, BookingStatus.ACTIVE)
                .stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getBookingsByLot(Long lotId) {
        return bookingRepository.findByLotId(lotId)
                .stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getBookingsByStatus(BookingStatus status) {
        return bookingRepository.findByStatus(status)
                .stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getBookingHistory(Long userId) {
        List<Booking> completed = bookingRepository
                .findByUserIdAndStatus(userId, BookingStatus.COMPLETED);
        List<Booking> cancelled = bookingRepository
                .findByUserIdAndStatus(userId, BookingStatus.CANCELLED);

        return java.util.stream.Stream
                .concat(completed.stream(), cancelled.stream())
                .map(this::mapToResponse)
                .sorted((a, b) -> b.getCreatedAt()
                        .compareTo(a.getCreatedAt()))
                 .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> getOccupiedSpotIds(Long lotId, LocalDateTime start, LocalDateTime end) {
        logger.info("Checking occupied spots for lot {} between {} and {}", lotId, start, end);
        return bookingRepository.findOccupiedSpotIds(lotId, start, end);
    }

    // ── CALCULATE FARE ────────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public Double calculateFare(Long bookingId, Long userId) {
        Booking booking = findBookingOrThrow(bookingId);
        validateOwnership(booking, userId);

        LocalDateTime end = booking.getCheckOutTime() != null
                ? booking.getCheckOutTime() : LocalDateTime.now();
        LocalDateTime start = booking.getCheckInTime() != null
                ? booking.getCheckInTime() : booking.getStartTime();
        return computeFare(start, end, booking.getPricePerHour());
    }

    // ── AUTO-CANCEL EXPIRED ───────────────────────────────────────
    @Override
    public void cancelExpiredBookings() {
        LocalDateTime graceDeadline = LocalDateTime.now()
                .minusMinutes(gracePeriodMinutes);

        List<Booking> expired = bookingRepository
                .findExpiredPreBookings(graceDeadline);

        logger.info("Found {} expired bookings to auto-cancel",
            expired.size());

        for (Booking booking : expired) {
            booking.setStatus(BookingStatus.CANCELLED);
            booking.setNotes(
                "Auto-cancelled: check-in grace period expired");
            bookingRepository.save(booking);

            try {
                spotFeignClient.releaseSpot(booking.getSpotId());
                lotFeignClient.incrementAvailableSpots(booking.getLotId());
            } catch (Exception e) {
                logger.warn(
                    "Failed to release resources for expired booking {}: {}",
                    booking.getId(), e.getMessage());
            }

            UserResponse user = getUserInfo(booking.getUserId());
            eventPublisher.publishBookingEvent(booking, "BOOKING_EXPIRED", user.getEmail(), user.getPhone());
            logger.info("Auto-cancelled expired booking: {}",
                booking.getId());
        }
    }

    private UserResponse getUserInfo(Long userId) {
        try {
            return authFeignClient.getUserById(userId);
        } catch (Exception e) {
            logger.warn("Failed to fetch user info for userId {}: {}", userId, e.getMessage());
            return UserResponse.builder()
                    .id(userId)
                    .email(null)
                    .phone(null)
                    .build();
        }
    }

    // ── PRIVATE HELPERS ───────────────────────────────────────────

    /**
     * Fare = MAX(1 hour, actual duration) × pricePerHour
     * Minimum 1-hour charge always applies.
     */
    private double computeFare(LocalDateTime start,
                                LocalDateTime end,
                                double pricePerHour) {
        long minutes = Duration.between(start, end).toMinutes();
        double hours = Math.max(1.0, minutes / 60.0);
        return Math.round(hours * pricePerHour * 100.0) / 100.0;
    }

    private void validateTimeWindow(LocalDateTime start,
                                     LocalDateTime end) {
        // Add a small grace period (e.g., 2 mins) for advance bookings to handle clock skew
        LocalDateTime now = LocalDateTime.now().minusMinutes(2);
        
        if (start.isBefore(now)) {
            throw new IllegalArgumentException(
                "Start time cannot be in the past");
        }
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException(
                "End time must be after start time");
        }
        if (Duration.between(start, end).toMinutes() < 60) {
            throw new IllegalArgumentException(
                "Minimum booking duration is 1 hour");
        }
    }

    private void validateOwnership(Booking booking, Long userId) {
        if (!booking.getUserId().equals(userId)) {
            throw new BookingNotAllowedException(
                "You are not authorized to modify this booking");
        }
    }

    private Booking findBookingOrThrow(Long bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException(
                    "Booking not found with id: " + bookingId));
    }

    private BookingResponse mapToResponse(Booking booking) {
        return BookingResponse.builder()
                .id(booking.getId())
                .userId(booking.getUserId())
                .vehicleId(booking.getVehicleId())
                .lotId(booking.getLotId())
                .spotId(booking.getSpotId())
                .vehiclePlate(booking.getVehiclePlate())
                .vehicleType(booking.getVehicleType())
                .bookingType(booking.getBookingType())
                .status(booking.getStatus())
                .startTime(booking.getStartTime())
                .endTime(booking.getEndTime())
                .checkInTime(booking.getCheckInTime())
                .checkOutTime(booking.getCheckOutTime())
                .pricePerHour(booking.getPricePerHour())
                .estimatedFare(booking.getEstimatedFare())
                .depositAmount(booking.getDepositAmount())
                .totalFare(booking.getTotalFare())
                .paymentId(booking.getPaymentId())
                .notes(booking.getNotes())
                .createdAt(booking.getCreatedAt())
                .updatedAt(booking.getUpdatedAt())
                .build();
    }
}