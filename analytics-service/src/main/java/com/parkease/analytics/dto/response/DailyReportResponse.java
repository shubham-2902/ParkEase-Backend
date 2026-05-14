package com.parkease.analytics.dto.response;

import lombok.*;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailyReportResponse {

    private Long   lotId;
    private String date;
    private Long   totalBookings;
    private Long   completedBookings;
    private Long   cancelledBookings;
    private Double totalRevenue;
    private Double currentOccupancyRate;
    private Double averageDurationMinutes;
    private List<PeakHourResponse> peakHours;
}