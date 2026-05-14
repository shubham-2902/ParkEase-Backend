package com.parkease.analytics.dto.response;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpotTypeUtilisationResponse {

    private Long   lotId;
    private String spotType;
    private Long   totalBookings;
    private Double utilisationPercent;
}