package com.parkease.parkinglot.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.parkease.parkinglot.enums.LotStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParkingLotResponse {

    @JsonProperty("id")
    private Long       id;

    @JsonProperty("name")
    private String     name;

    @JsonProperty("address")
    private String     address;

    @JsonProperty("city")
    private String     city;

    @JsonProperty("state")
    private String     state;

    @JsonProperty("pincode")
    private String     pincode;
    private Double     latitude;
    private Double     longitude;
    private Integer    totalSpots;
    @JsonProperty("availableSpots")
    private Integer    availableSpots;

    @JsonProperty("managerId")
    private Long       managerId;

    @JsonProperty("isOpen")
    private Boolean    isOpen;
    private LocalTime  openTime;
    private LocalTime  closeTime;
    private String     imageUrl;
    private String     description;
    private Double     pricePerHour;
    private LotStatus  status;
    private String     rejectionReason;

    // Computed field — distance from search point (set during nearby search)
    private Double     distanceKm;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}