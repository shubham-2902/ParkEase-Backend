package com.parkease.analytics.service.impl;

import com.parkease.analytics.dto.response.*;
import com.parkease.analytics.entity.BookingLog;
import com.parkease.analytics.entity.OccupancyLog;
import com.parkease.analytics.exception.AnalyticsDataNotFoundException;
import com.parkease.analytics.exception.InvalidDateRangeException;
import com.parkease.analytics.exception.InvalidLotException;
import com.parkease.analytics.repository.BookingLogRepository;
import com.parkease.analytics.repository.OccupancyLogRepository;
import com.parkease.analytics.service.AnalyticsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class AnalyticsServiceImpl implements AnalyticsService {

    private static final Logger logger =
        LoggerFactory.getLogger(AnalyticsServiceImpl.class);

    private static final String BOOKING_CHECKED_OUT = "BOOKING_CHECKED_OUT";
    private static final String INVALID_LOT_MSG = "Lot ID must be a positive number. Received: ";

    private final BookingLogRepository   bookingLogRepository;
    private final OccupancyLogRepository occupancyLogRepository;

    public AnalyticsServiceImpl(BookingLogRepository bookingLogRepository, 
                                 OccupancyLogRepository occupancyLogRepository) {
        this.bookingLogRepository = bookingLogRepository;
        this.occupancyLogRepository = occupancyLogRepository;
    }

    // ── OCCUPANCY RATE ────────────────────────────────────────────
    /**
     * Gets real-time occupancy for a specific lot.
     * Uses the latest OccupancyLog snapshot.
     *
     * Rate = (occupiedSpots / totalSpots) × 100
     */
    @Override
    public OccupancyRateResponse getOccupancyRate(Long lotId) {

        // Validate lot ID
        if (lotId == null || lotId <= 0) {
            throw new InvalidLotException(
                INVALID_LOT_MSG + lotId);
        }

        logger.info("Getting occupancy rate for lot: {}", lotId);

        Optional<OccupancyLog> latest =
            occupancyLogRepository
                .findTopByLotIdOrderBySnapshotTimeDesc(lotId);

        // Throw specific exception instead of returning empty response
        if (latest.isEmpty()) {
            throw new AnalyticsDataNotFoundException(
                "No occupancy data found for lot: " + lotId +
                ". Lot may be new or has no bookings yet.");
        }

        OccupancyLog log = latest.get();
        String status = classifyOccupancy(log.getOccupancyRate());

        return OccupancyRateResponse.builder()
                .lotId(lotId)
                .totalSpots(log.getTotalSpots())
                .occupiedSpots(log.getOccupiedSpots())
                .availableSpots(log.getAvailableSpots())
                .occupancyRate(log.getOccupancyRate())
                .status(status)
                .lastUpdated(log.getSnapshotTime().toString())
                .build();
    }
    // ── ALL LOTS OCCUPANCY ────────────────────────────────────────
    @Override
    public List<OccupancyRateResponse> getAllLotsOccupancy() {
        // Get distinct lot IDs from occupancy logs
        List<OccupancyLog> allLogs = occupancyLogRepository.findAll();

        return allLogs.stream()
                .map(OccupancyLog::getLotId)
                .distinct()
                .map(this::getOccupancyRate)
                .toList();
    }

    // ── PEAK HOURS ────────────────────────────────────────────────
    /**
     * Returns the top 5 busiest hours for a lot.
     * Based on average occupancy rate per hour from OccupancyLog.
     */
    @Override
    public List<PeakHourResponse> getPeakHours(Long lotId) {

        if (lotId == null || lotId <= 0) {
            throw new InvalidLotException(
                "Lot ID must be a positive number");
        }

        logger.info("Getting peak hours for lot: {}", lotId);

        List<Object[]> results =
            occupancyLogRepository.getPeakHours(lotId);

        if (results.isEmpty()) {
            throw new AnalyticsDataNotFoundException(
                "No peak hour data found for lot: " + lotId +
                ". Not enough booking history available yet.");
        }

        return results.stream()
                .limit(5)
                .map(row -> {
                    int    hour    = ((Number) row[0]).intValue();
                    double avgRate = ((Number) row[1]).doubleValue();

                    return PeakHourResponse.builder()
                            .lotId(lotId)
                            .hour(hour)
                            .hourLabel(formatHourLabel(hour))
                            .avgOccupancyRate(
                                Math.round(avgRate * 100.0) / 100.0)
                            .category(classifyOccupancy(avgRate))
                            .build();
                })
                .toList();
    }


    // ── HOURLY BREAKDOWN ──────────────────────────────────────────
    /**
     * Returns average occupancy for all 24 hours.
     * Used for hourly bar chart in manager dashboard.
     */
    @Override
    public List<PeakHourResponse> getHourlyBreakdown(Long lotId) {
        logger.info("Getting hourly breakdown for lot: {}", lotId);

        List<Object[]> results =
            occupancyLogRepository.getHourlyAvgOccupancy(lotId);

        return results.stream()
                .map(row -> {
                    int    hour    = ((Number) row[0]).intValue();
                    double avgRate = ((Number) row[1]).doubleValue();

                    return PeakHourResponse.builder()
                            .lotId(lotId)
                            .hour(hour)
                            .hourLabel(formatHourLabel(hour))
                            .avgOccupancyRate(
                                Math.round(avgRate * 100.0) / 100.0)
                            .category(classifyOccupancy(avgRate))
                            .build();
                })
                .toList();
    }

    // ── REVENUE REPORT ────────────────────────────────────────────
    /**
     * Revenue report for a lot in a date range.
     * Aggregates from BookingLog using completed bookings.
     */
    @Override
    public RevenueReportResponse getRevenueByLot(Long lotId,
                                                   LocalDateTime from,
                                                   LocalDateTime to) {
        if (lotId == null || lotId <= 0) {
            throw new InvalidLotException(
                INVALID_LOT_MSG + lotId);
        }

        // Validate date range if both provided
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidDateRangeException(
                "Start date '" + from +
                "' must be before end date '" + to + "'");
        }

        // Validate date range not too large (max 1 year)
        if (from != null && to != null) {
            long daysBetween = java.time.Duration
                .between(from, to).toDays();
            if (daysBetween > 365) {
                throw new InvalidDateRangeException(
                    "Date range cannot exceed 365 days. " +
                    "Requested: " + daysBetween + " days.");
            }
        }

        logger.info("Getting revenue for lot {} from {} to {}",
            lotId, from, to);

        LocalDateTime fromDate = from != null
            ? from : LocalDateTime.of(2020, 1, 1, 0, 0);
        LocalDateTime toDate   = to   != null
            ? to   : LocalDateTime.now();

        Double totalRevenue =
            bookingLogRepository.sumRevenueByLotAndDateRange(
                lotId, fromDate, toDate);

        Long totalBookings =
            bookingLogRepository.countByLotIdAndEventType(
                lotId, BOOKING_CHECKED_OUT);

        // No data at all for this lot
        if (totalBookings == null || totalBookings == 0) {
            throw new AnalyticsDataNotFoundException(
                "No completed bookings found for lot: " + lotId +
                " in the specified date range.");
        }

        double avgFare = (totalRevenue != null && totalBookings > 0)
                ? totalRevenue / totalBookings : 0.0;

        List<Object[]> dailyRows =
            bookingLogRepository.getDailyRevenue(
                lotId, fromDate, toDate);

        List<Map<String, Object>> dailyBreakdown = new ArrayList<>();
        for (Object[] row : dailyRows) {
            Map<String, Object> entry = new HashMap<>();
            entry.put("date",     row[0].toString());
            entry.put("bookings", row[1]);
            entry.put("revenue",  row[2]);
            dailyBreakdown.add(entry);
        }

        return RevenueReportResponse.builder()
                .lotId(lotId)
                .totalRevenue(totalRevenue != null ? totalRevenue : 0.0)
                .totalBookings(totalBookings)
                .averageFare(Math.round(avgFare * 100.0) / 100.0)
                .currency("INR")
                .fromDate(fromDate.toLocalDate().toString())
                .toDate(toDate.toLocalDate().toString())
                .dailyBreakdown(dailyBreakdown)
                .build();
    }

    // ── SPOT TYPE UTILISATION ─────────────────────────────────────
    /**
     * Shows which spot types (COMPACT, STANDARD, EV, etc.)
     * are most frequently booked in a lot.
     */
    @Override
    public List<SpotTypeUtilisationResponse> getSpotTypeUtilisation(
            Long lotId) {

        if (lotId == null || lotId <= 0) {
            throw new InvalidLotException(
                "Lot ID must be a positive number");
        }

        List<Object[]> results =
            bookingLogRepository.getSpotTypeUtilisation(lotId);

        if (results.isEmpty()) {
            throw new AnalyticsDataNotFoundException(
                "No spot type data found for lot: " + lotId);
        }

        long total = results.stream()
                .mapToLong(row -> ((Number) row[1]).longValue())
                .sum();

        return results.stream()
                .map(row -> {
                    String spotType = (String) row[0];
                    long   count    = ((Number) row[1]).longValue();
                    double percent  = total > 0
                        ? Math.round((double) count
                            / total * 100 * 100.0) / 100.0
                        : 0.0;

                    return SpotTypeUtilisationResponse.builder()
                            .lotId(lotId)
                            .spotType(spotType)
                            .totalBookings(count)
                            .utilisationPercent(percent)
                            .build();
                })
                .toList();
    }
    // ── AVERAGE PARKING DURATION ──────────────────────────────────
    /**
     * Average parking duration in minutes for a lot.
     * Computed from completed bookings with checkIn + checkOut.
     */
    @Override
    public Double getAvgParkingDuration(Long lotId) {
        Double avg = bookingLogRepository.avgDurationByLot(lotId);
        return avg != null
            ? Math.round(avg * 100.0) / 100.0
            : 0.0;
    }

    // ── DAILY REPORT ──────────────────────────────────────────────
    /**
     * Comprehensive daily report for a lot.
     * Used by manager to download daily summary.
     */
    @Override
    public DailyReportResponse generateDailyReport(Long lotId,
                                                     String date) {
        // Validate lot ID
        if (lotId == null || lotId <= 0) {
            throw new InvalidLotException(
                INVALID_LOT_MSG + lotId);
        }

        // Validate date format
        LocalDate reportDate;
        try {
            reportDate = LocalDate.parse(date);
        } catch (Exception e) {
            throw new InvalidDateRangeException(
                "Invalid date format: '" + date +
                "'. Expected format: YYYY-MM-DD");
        }

        // Cannot generate report for future dates
        if (reportDate.isAfter(LocalDate.now())) {
            throw new InvalidDateRangeException(
                "Cannot generate report for future date: " + date);
        }

        logger.info("Generating daily report for lot {} on {}",
            lotId, date);

        LocalDateTime from = reportDate.atStartOfDay();
        LocalDateTime to   = reportDate.atTime(LocalTime.MAX);

        List<BookingLog> dayLogs =
            bookingLogRepository.findCompletedByLotAndDateRange(
                lotId, from, to);

        long totalBookings =
            bookingLogRepository.countByLotIdAndEventType(
                lotId, "BOOKING_CREATED");
        long completedBookings = dayLogs.size();
        long cancelledBookings =
            bookingLogRepository.countByLotIdAndEventType(
                lotId, "BOOKING_CANCELLED");

        Double dailyRevenue =
            bookingLogRepository.sumRevenueByLotAndDateRange(
                lotId, from, to);

        OccupancyRateResponse occupancy;
        try {
            occupancy = getOccupancyRate(lotId);
        } catch (AnalyticsDataNotFoundException e) {
            // Lot exists but no occupancy data yet
            occupancy = OccupancyRateResponse.builder()
                    .lotId(lotId)
                    .occupancyRate(0.0)
                    .status("NO_DATA")
                    .build();
        }

        Double avgDuration = getAvgParkingDuration(lotId);

        List<PeakHourResponse> peakHours;
        try {
            peakHours = getPeakHours(lotId);
        } catch (AnalyticsDataNotFoundException e) {
            peakHours = List.of();
        }

        return DailyReportResponse.builder()
                .lotId(lotId)
                .date(date)
                .totalBookings(totalBookings)
                .completedBookings(completedBookings)
                .cancelledBookings(cancelledBookings)
                .totalRevenue(dailyRevenue != null ? dailyRevenue : 0.0)
                .currentOccupancyRate(occupancy.getOccupancyRate())
                .averageDurationMinutes(avgDuration)
                .peakHours(peakHours)
                .build();
    }

    // ── PLATFORM SUMMARY ──────────────────────────────────────────
    /**
     * Platform-wide analytics for admin dashboard.
     * Aggregates across ALL lots.
     */
    @Override
    public PlatformSummaryResponse getPlatformSummary() {
        logger.info("Generating platform summary");

        // Booking counts
        Long totalBookings =
            bookingLogRepository.countByEventType("BOOKING_CREATED");
        Long completedBookings =
            bookingLogRepository.countByEventType(BOOKING_CHECKED_OUT);
        Long cancelledBookings =
            bookingLogRepository.countByEventType("BOOKING_CANCELLED");
        Long activeBookings =
            bookingLogRepository.countByEventType("BOOKING_CHECKED_IN");

        // Platform revenue
        Double totalRevenue = bookingLogRepository.sumPlatformRevenue();

        // Average fare
        double avgFare = (completedBookings != null
                && completedBookings > 0 && totalRevenue != null)
                ? totalRevenue / completedBookings : 0.0;

        // Top lots by bookings
        List<Object[]> topLotsRaw =
            bookingLogRepository.getMostBookedLots();
        List<Map<String, Object>> topLots = new ArrayList<>();
        topLotsRaw.stream().limit(5).forEach(row -> {
            Map<String, Object> entry = new HashMap<>();
            entry.put("lotId",         row[0]);
            entry.put("totalBookings", row[1]);
            topLots.add(entry);
        });

        // Vehicle type breakdown
        List<Object[]> vehicleRaw =
            bookingLogRepository.getVehicleTypeBreakdown();
        List<Map<String, Object>> vehicleBreakdown = new ArrayList<>();
        vehicleRaw.forEach(row -> {
            Map<String, Object> entry = new HashMap<>();
            entry.put("vehicleType", row[0]);
            entry.put("count",       row[1]);
            vehicleBreakdown.add(entry);
        });

        return PlatformSummaryResponse.builder()
                .totalBookings(
                    totalBookings != null ? totalBookings : 0L)
                .activeBookings(
                    activeBookings != null ? activeBookings : 0L)
                .completedBookings(
                    completedBookings != null ? completedBookings : 0L)
                .cancelledBookings(
                    cancelledBookings != null ? cancelledBookings : 0L)
                .totalRevenue(
                    totalRevenue != null ? totalRevenue : 0.0)
                .currency("INR")
                .topLotsByBookings(topLots)
                .vehicleTypeBreakdown(vehicleBreakdown)
                .platformAvgFare(
                    Math.round(avgFare * 100.0) / 100.0)
                .generatedAt(LocalDateTime.now().toString())
                .build();
    }

    // ── PRIVATE HELPERS ───────────────────────────────────────────

    /**
     * Classifies occupancy rate into human-readable status.
     */
    private String classifyOccupancy(double rate) {
        if (rate >= 90) return "FULL";
        if (rate >= 70) return "HIGH";
        if (rate >= 40) return "MEDIUM";
        return "LOW";
    }

    /**
     * Formats hour integer to readable label.
     * e.g. 9 → "09:00 - 10:00"
     */
    private String formatHourLabel(int hour) {
        return String.format("%02d:00 - %02d:00", hour, (hour + 1) % 24);
    }
}