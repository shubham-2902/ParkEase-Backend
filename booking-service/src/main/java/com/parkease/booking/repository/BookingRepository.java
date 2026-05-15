package com.parkease.booking.repository;

import com.parkease.booking.entity.Booking;
import com.parkease.booking.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserId(Long userId);

    List<Booking> findByUserIdAndStatus(Long userId, BookingStatus status);

    List<Booking> findByLotId(Long lotId);

    List<Booking> findByLotIdAndStatus(Long lotId, BookingStatus status);

    List<Booking> findBySpotId(Long spotId);

    List<Booking> findByVehicleId(Long vehicleId);

    @Query("SELECT b FROM Booking b WHERE b.spotId = :spotId " +
           "AND b.status IN ('RESERVED', 'ACTIVE')")
    Optional<Booking> findActiveBookingBySpotId(@Param("spotId") Long spotId);

    List<Booking> findByStatus(BookingStatus status);

    Long countByLotIdAndStatus(Long lotId, BookingStatus status);

    Long countByUserId(Long userId);

    List<Booking> findByVehiclePlate(String vehiclePlate);

    // Find expired pre-bookings for auto-cancel scheduler
    @Query("SELECT b FROM Booking b " +
           "WHERE b.status = 'RESERVED' " +
           "AND b.startTime < :graceDeadline " +
           "AND b.checkInTime IS NULL")
    List<Booking> findExpiredPreBookings(
            @Param("graceDeadline") LocalDateTime graceDeadline);

    // Double booking check — same spot, overlapping time
    @Query("SELECT COUNT(b) FROM Booking b " +
           "WHERE b.spotId = :spotId " +
           "AND b.status IN ('RESERVED', 'ACTIVE') " +
           "AND b.startTime < :endTime " +
           "AND b.endTime > :startTime")
    Long countOverlappingBookings(
            @Param("spotId")    Long spotId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime")   LocalDateTime endTime);
            
    // Get all spot IDs that have a booking in this window
    @Query("SELECT DISTINCT b.spotId FROM Booking b " +
           "WHERE b.lotId = :lotId " +
           "AND b.status IN ('RESERVED', 'ACTIVE') " +
           "AND b.startTime < :endTime " +
           "AND b.endTime > :startTime")
    List<Long> findOccupiedSpotIds(
            @Param("lotId")     Long lotId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime")   LocalDateTime endTime);

    // Bookings in date range for analytics
    @Query("SELECT b FROM Booking b WHERE b.lotId = :lotId " +
           "AND b.createdAt BETWEEN :from AND :to")
    List<Booking> findByLotIdAndDateRange(
            @Param("lotId") Long lotId,
            @Param("from")  LocalDateTime from,
            @Param("to")    LocalDateTime to);
}