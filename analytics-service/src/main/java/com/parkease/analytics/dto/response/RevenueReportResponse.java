package com.parkease.analytics.dto.response;

import lombok.*;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RevenueReportResponse {

    private Long                   lotId;
    private Double                 totalRevenue;
    private Long                   totalBookings;
    private Double                 averageFare;
    private String                 currency;
    private String                 fromDate;
    private String                 toDate;
    private List<Map<String, Object>> dailyBreakdown;
}