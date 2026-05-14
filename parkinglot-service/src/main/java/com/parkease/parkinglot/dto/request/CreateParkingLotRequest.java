package com.parkease.parkinglot.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalTime;

@Data
public class CreateParkingLotRequest {

    @NotBlank(message = "Lot name is required")
    @Size(min = 3, max = 100)
    private String name;

    @NotBlank(message = "Address is required")
    private String address;

    @NotBlank(message = "City is required")
    private String city;

    @NotBlank(message = "State is required")
    private String state;

    @NotBlank(message = "Pincode is required")
    @Pattern(regexp = "^[1-9][0-9]{5}$", message = "Enter a valid 6-digit pincode")
    private String pincode;

    @NotNull(message = "Latitude is required")
    @DecimalMin(value = "-90.0",  message = "Latitude must be >= -90")
    @DecimalMax(value = "90.0",   message = "Latitude must be <= 90")
    private Double latitude;

    @NotNull(message = "Longitude is required")
    @DecimalMin(value = "-180.0", message = "Longitude must be >= -180")
    @DecimalMax(value = "180.0",  message = "Longitude must be <= 180")
    private Double longitude;

    @NotNull(message = "Total spots is required")
    @Min(value = 1, message = "Must have at least 1 spot")
    @Max(value = 10000, message = "Cannot exceed 10,000 spots")
    private Integer totalSpots;

    @NotNull(message = "Price per hour is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Price must be > 0")
    private Double pricePerHour;

    private LocalTime openTime;
    private LocalTime closeTime;
    private String    imageUrl;
    private String    description;
}