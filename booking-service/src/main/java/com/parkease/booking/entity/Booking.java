package com.parkease.booking.entity;

import com.parkease.booking.enums.BookingStatus;
import com.parkease.booking.enums.BookingType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Booking Entity — links driver, vehicle, spot, and time window.
 *
 * Flow:
 * Driver selects vehicle → books spot → checks in → checks out
 * → booking-service publishes event → payment-service processes payment
 */
@Entity
@Table(
    name = "bookings",
    indexes = {
        @Index(name = "idx_user_id",    columnList = "userId"),
        @Index(name = "idx_lot_id",     columnList = "lotId"),
        @Index(name = "idx_spot_id",    columnList = "spotId"),
        @Index(name = "idx_vehicle_id", columnList = "vehicleId"),
        @Index(name = "idx_status",     columnList = "status"),
        @Index(name = "idx_created_at", columnList = "createdAt")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // FK to auth-service User (DRIVER)
    @Column(nullable = false)
    private Long userId;

    // FK to vehicle-service Vehicle
    // Stored so payment-service can reference it
    @Column(nullable = false)
    private Long vehicleId;

    // FK to parkinglot-service ParkingLot
    @Column(nullable = false)
    private Long lotId;

    // FK to spot-service ParkingSpot
    @Column(nullable = false)
    private Long spotId;

    // Captured at booking time from vehicle-service
    @Column(nullable = false)
    private String vehiclePlate;

    @Column(nullable = false)
    private String vehicleType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingType bookingType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private BookingStatus status = BookingStatus.RESERVED;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column(nullable = false)
    private LocalDateTime endTime;

    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;

    // Snapshot of spot price at booking time
    @Column(nullable = false)
    private Double pricePerHour;

    private Double estimatedFare;

    @Builder.Default
    private Double depositAmount = 0.0;

    // Set at checkout — used by payment-service
    private Double totalFare;

    // Set after payment-service processes payment
    private Long paymentId;

    private String notes;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}