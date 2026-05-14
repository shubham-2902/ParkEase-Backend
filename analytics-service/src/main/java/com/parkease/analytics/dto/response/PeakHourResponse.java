package com.parkease.analytics.dto.response;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PeakHourResponse {

    private Long    lotId;
    private Integer hour;             // 0-23 (24-hour format)
    private String  hourLabel;        // e.g. "09:00 - 10:00"
    private Double  avgOccupancyRate; // average % during this hour
    private String  category;         // PEAK, HIGH, MODERATE, LOW
}