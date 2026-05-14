package com.parkease.booking.dto.response;

import com.parkease.booking.enums.BookingStatus;
import com.parkease.booking.enums.BookingType;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingResponse {

    private Long          id;
    private Long          userId;
    private Long          vehicleId;
    private Long          lotId;
    private Long          spotId;
    private String        vehiclePlate;
    private String        vehicleType;
    private BookingType   bookingType;
    private BookingStatus status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;
    private Double        pricePerHour;
    private Double        estimatedFare;
    private Double        depositAmount;
    private Double        totalFare;
    private Long          paymentId;
    private String        notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}