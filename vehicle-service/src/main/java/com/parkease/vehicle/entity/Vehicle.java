package com.parkease.vehicle.entity;

import com.parkease.vehicle.enums.VehicleType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Vehicle Entity — represents one registered vehicle.
 *
 * Key design points:
 *  - One driver (ownerId) can have MULTIPLE vehicles
 *  - licensePlate must be unique across ALL owners
 *  - isEV flag cross-referenced by booking-service
 *    when assigning EV-charging spots
 *  - isActive = false means soft-deleted
 */
@Entity
@Table(
    name = "vehicles",
    indexes = {
        @Index(name = "idx_owner_id",      columnList = "ownerId"),
        @Index(name = "idx_license_plate", columnList = "licensePlate"),
        @Index(name = "idx_vehicle_type",  columnList = "vehicleType"),
        @Index(name = "idx_is_active",     columnList = "isActive")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // FK to auth-service User (DRIVER role)
    @Column(nullable = false)
    private Long ownerId;

    // License plate — globally unique on platform
    @Column(nullable = false, unique = true)
    private String licensePlate;

    @Column(nullable = false)
    private String make;

    @Column(nullable = false)
    private String model;

    @Column
    private String color;

    @Column(name = "vehicle_year")
    private Integer year;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VehicleType vehicleType;

    // EV flag — true means eligible for EV charging spots
    @Column(nullable = false)
    @Builder.Default
    private Boolean isEV = false;

    // Soft delete flag
    @Column(nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column
    private LocalDate registrationExpiry;

    @Column
    private String insuranceNumber;

    @Column
    private LocalDate insuranceExpiry;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
