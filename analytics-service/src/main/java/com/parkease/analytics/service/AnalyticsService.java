package com.parkease.analytics.service;

import com.parkease.analytics.dto.response.*;

import java.time.LocalDateTime;
import java.util.List;

public interface AnalyticsService {

    // Occupancy
    OccupancyRateResponse       getOccupancyRate(Long lotId);
    List<OccupancyRateResponse> getAllLotsOccupancy();
    List<PeakHourResponse>      getPeakHours(Long lotId);
    List<PeakHourResponse>      getHourlyBreakdown(Long lotId);

    // Revenue
    RevenueReportResponse getRevenueByLot(Long lotId,
                                           LocalDateTime from,
                                           LocalDateTime to);

    // Spot utilisation
    List<SpotTypeUtilisationResponse> getSpotTypeUtilisation(Long lotId);

    // Duration
    Double getAvgParkingDuration(Long lotId);

    // Daily report
    DailyReportResponse generateDailyReport(Long lotId, String date);

    // Platform-wide (Admin dashboard)
    PlatformSummaryResponse getPlatformSummary();
}