package com.parkease.analytics.dto.response;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OccupancyRateResponse {

    private Long   lotId;
    private Integer totalSpots;
    private Integer occupiedSpots;
    private Integer availableSpots;
    private Double  occupancyRate;    // percentage 0-100
    private String  status;           // LOW, MEDIUM, HIGH, FULL
    private String  lastUpdated;
}