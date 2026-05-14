package com.parkease.spot.dto.request;

import com.parkease.spot.enums.SpotType;
import com.parkease.spot.enums.VehicleType;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class UpdateSpotRequest {

    @Size(max = 20)
    private String spotNumber;

    @Min(value = 0)
    @Max(value = 100)
    private Integer floor;

    private SpotType    spotType;
    private VehicleType vehicleType;

    @DecimalMin(value = "0.0", inclusive = false)
    private Double pricePerHour;

    private Boolean isEVCharging;
    private Boolean isHandicapped;
}