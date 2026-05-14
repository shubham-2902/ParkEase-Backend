package com.parkease.spot.dto.request;

import com.parkease.spot.enums.SpotType;
import com.parkease.spot.enums.VehicleType;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;

/**
 * BulkCreateSpotRequest — for managers onboarding a new lot quickly.
 *
 * Strategy: define a prefix + range.
 * Example: prefix="A-", startNumber=1, count=50
 * Creates spots: A-1, A-2, ... A-50 all with same type and price.
 *
 * Or provide explicit spotNumbers list for custom naming.
 */
@Data
public class BulkCreateSpotRequest {

    @NotNull(message = "Lot ID is required")
    private Long lotId;

    @Min(value = 0, message = "Floor must be >= 0")
    private Integer floor = 0;

    private SpotType spotType;

    @NotNull(message = "Vehicle type is required")
    private VehicleType vehicleType;

    @NotNull(message = "Price per hour is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Price must be > 0")
    private Double pricePerHour;

    private Boolean isEVCharging  = false;
    private Boolean isHandicapped = false;

    // Option A: Auto-generate names with prefix + count
    private String spotPrefix;    // e.g. "A-"

    @Min(value = 1, message = "Start number must be >= 1")
    private Integer startNumber;  // e.g. 1

    @Min(value = 1, message = "Count must be >= 1")
    @Max(value = 500, message = "Cannot bulk-create more than 500 spots at once")
    private Integer count;        // e.g. 50

    // Option B: Explicit list of spot numbers
    private List<String> spotNumbers;
}