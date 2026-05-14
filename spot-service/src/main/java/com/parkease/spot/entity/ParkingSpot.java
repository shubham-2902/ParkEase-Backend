package com.parkease.spot.entity;

import com.parkease.spot.enums.SpotStatus;
import com.parkease.spot.enums.SpotType;
import com.parkease.spot.enums.VehicleType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * ParkingSpot Entity — represents one physical parking space.
 *
 * Key design points:
 *  - Each spot belongs to exactly one ParkingLot (lotId FK)
 *  - spotNumber + lotId must be unique (no duplicate spot numbers per lot)
 *  - status transitions: AVAILABLE → RESERVED → OCCUPIED → AVAILABLE
 *  - isEVCharging and isHandicapped are feature flags for filtering
 *  - pricePerHour can override the lot-level price
 */
@Entity
@Table(
    name = "parking_spots",
    uniqueConstraints = {
        // No two spots in the same lot can have the same spot number
        @UniqueConstraint(
            name = "uq_lot_spot_number",
            columnNames = {"lot_id", "spot_number"}
        )
    },
    indexes = {
        @Index(name = "idx_lot_id",     columnList = "lot_id"),
        @Index(name = "idx_status",     columnList = "status"),
        @Index(name = "idx_spot_type",  columnList = "spot_type"),
        @Index(name = "idx_lot_status", columnList = "lot_id, status")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class ParkingSpot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // FK to parkinglot-service ParkingLot
    @Column(name = "lot_id", nullable = false)
    private Long lotId;

    // Human-readable spot identifier e.g. "A-101", "B-205"
    @Column(name = "spot_number", nullable = false)
    private String spotNumber;

    // Floor or level within the parking structure (0 = ground)
    @Column(nullable = false)
    @Builder.Default
    private Integer floor = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "spot_type", nullable = true)
    private SpotType spotType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VehicleType vehicleType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private SpotStatus status = SpotStatus.AVAILABLE;

    // EV charging point available at this spot
    @Column(name = "is_ev_charging", nullable = false)
    @Builder.Default
    private Boolean isEVCharging = false;

    // Handicapped accessible spot
    @Column(nullable = false)
    @Builder.Default
    private Boolean isHandicapped = false;

    // Per-spot pricing (can differ from lot-level price)
    @Column(nullable = false)
    private Double pricePerHour;

    // Set when spot is reserved/occupied — cleared on release
    private Long currentBookingId;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}