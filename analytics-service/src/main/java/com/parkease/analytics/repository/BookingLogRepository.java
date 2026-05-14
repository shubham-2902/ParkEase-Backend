package com.parkease.analytics.repository;

import com.parkease.analytics.entity.BookingLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface BookingLogRepository
        extends JpaRepository<BookingLog, Long> {

    List<BookingLog> findByLotId(Long lotId);

    List<BookingLog> findByUserId(Long userId);

    List<BookingLog> findByStatus(String status);

    // Completed bookings for a lot in date range (for revenue)
    @Query("SELECT b FROM BookingLog b " +
           "WHERE b.lotId = :lotId " +
           "AND b.eventType = 'BOOKING_CHECKED_OUT' " +
           "AND b.loggedAt BETWEEN :from AND :to")
    List<BookingLog> findCompletedByLotAndDateRange(
            @Param("lotId") Long lotId,
            @Param("from")  LocalDateTime from,
            @Param("to")    LocalDateTime to);

    // Total revenue for a lot from booking logs
    @Query("SELECT COALESCE(SUM(b.totalFare), 0) FROM BookingLog b " +
           "WHERE b.lotId = :lotId " +
           "AND b.eventType = 'BOOKING_CHECKED_OUT'")
    Double sumRevenueByLotId(@Param("lotId") Long lotId);

    // Total revenue for a lot in date range
    @Query("SELECT COALESCE(SUM(b.totalFare), 0) FROM BookingLog b " +
           "WHERE b.lotId = :lotId " +
           "AND b.eventType = 'BOOKING_CHECKED_OUT' " +
           "AND b.loggedAt BETWEEN :from AND :to")
    Double sumRevenueByLotAndDateRange(
            @Param("lotId") Long lotId,
            @Param("from")  LocalDateTime from,
            @Param("to")    LocalDateTime to);

    // Platform-wide total revenue
    @Query("SELECT COALESCE(SUM(b.totalFare), 0) FROM BookingLog b " +
           "WHERE b.eventType = 'BOOKING_CHECKED_OUT'")
    Double sumPlatformRevenue();

    // Average parking duration for a lot
    @Query("SELECT COALESCE(AVG(b.durationMinutes), 0) FROM BookingLog b " +
           "WHERE b.lotId = :lotId " +
           "AND b.eventType = 'BOOKING_CHECKED_OUT' " +
           "AND b.durationMinutes IS NOT NULL")
    Double avgDurationByLot(@Param("lotId") Long lotId);

    // Spot type utilisation for a lot
    @Query("SELECT b.spotType, COUNT(b) FROM BookingLog b " +
           "WHERE b.lotId = :lotId " +
           "AND b.eventType = 'BOOKING_CREATED' " +
           "AND b.spotType IS NOT NULL " +
           "GROUP BY b.spotType " +
           "ORDER BY COUNT(b) DESC")
    List<Object[]> getSpotTypeUtilisation(@Param("lotId") Long lotId);

    // Vehicle type breakdown for platform
    @Query("SELECT b.vehicleType, COUNT(b) FROM BookingLog b " +
           "WHERE b.eventType = 'BOOKING_CREATED' " +
           "AND b.vehicleType IS NOT NULL " +
           "GROUP BY b.vehicleType")
    List<Object[]> getVehicleTypeBreakdown();

    // Total bookings count for a lot
    Long countByLotIdAndEventType(Long lotId, String eventType);

    // Daily revenue breakdown
    @Query(value = "SELECT DATE(b.logged_at) as date, " +
                   "COUNT(*) as bookings, " +
                   "COALESCE(SUM(b.total_fare), 0) as revenue " +
                   "FROM booking_logs b " +
                   "WHERE b.lot_id = :lotId " +
                   "AND b.event_type = 'BOOKING_CHECKED_OUT' " +
                   "AND b.logged_at BETWEEN :from AND :to " +
                   "GROUP BY DATE(b.logged_at) " +
                   "ORDER BY date ASC",
           nativeQuery = true)
    List<Object[]> getDailyRevenue(
            @Param("lotId") Long lotId,
            @Param("from")  LocalDateTime from,
            @Param("to")    LocalDateTime to);

    // Most booked cities (platform-wide)
    @Query("SELECT b.lotId, COUNT(b) as bookingCount " +
           "FROM BookingLog b " +
           "WHERE b.eventType = 'BOOKING_CREATED' " +
           "GROUP BY b.lotId " +
           "ORDER BY bookingCount DESC")
    List<Object[]> getMostBookedLots();

    // Total platform bookings
    Long countByEventType(String eventType);
}