package com.parkease.analytics.dto.response;

import lombok.*;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlatformSummaryResponse {

    // Booking metrics
    private Long   totalBookings;
    private Long   activeBookings;
    private Long   completedBookings;
    private Long   cancelledBookings;

    // Revenue metrics
    private Double totalRevenue;
    private String currency;

    // Top lots
    private List<Map<String, Object>> topLotsByBookings;

    // Vehicle breakdown
    private List<Map<String, Object>> vehicleTypeBreakdown;

    // Platform averages
    private Double platformAvgOccupancyRate;
    private Double platformAvgFare;
    private Double platformAvgDurationMinutes;

    private String generatedAt;
}