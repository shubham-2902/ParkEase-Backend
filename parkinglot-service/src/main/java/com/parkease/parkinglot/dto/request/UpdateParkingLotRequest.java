package com.parkease.parkinglot.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalTime;

@Data
public class UpdateParkingLotRequest {

    @Size(min = 3, max = 100)
    private String name;

    private String address;
    private String city;
    private String state;

    @Pattern(regexp = "^[1-9][0-9]{5}$", message = "Enter a valid 6-digit pincode")
    private String pincode;

    @DecimalMin(value = "-90.0")
    @DecimalMax(value = "90.0")
    private Double latitude;

    @DecimalMin(value = "-180.0")
    @DecimalMax(value = "180.0")
    private Double longitude;

    @DecimalMin(value = "0.0", inclusive = false)
    private Double pricePerHour;

    private Integer totalSpots;

    private LocalTime openTime;
    private LocalTime closeTime;
    private String    imageUrl;
    private String    description;
}