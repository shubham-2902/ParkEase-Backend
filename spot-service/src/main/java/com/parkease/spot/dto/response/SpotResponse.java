package com.parkease.spot.dto.response;

import com.parkease.spot.enums.SpotStatus;
import com.parkease.spot.enums.SpotType;
import com.parkease.spot.enums.VehicleType;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpotResponse {

    private Long        id;
    private Long        lotId;
    private String      spotNumber;
    private Integer     floor;
    private SpotType    spotType;
    private VehicleType vehicleType;
    private SpotStatus  status;
    private Boolean     isEVCharging;
    private Boolean     isHandicapped;
    private Double      pricePerHour;
    private Long        currentBookingId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}