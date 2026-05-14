package com.parkease.parkinglot.entity;

import com.parkease.parkinglot.enums.LotStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * ParkingLot Entity — mapped to 'parking_lots' table.
 *
 * Key design decisions:
 *  - latitude/longitude stored for Haversine geo search
 *  - availableSpots is decremented by booking-service via Feign
 *  - isOpen allows manager to toggle lot without admin involvement
 *  - status tracks admin approval lifecycle
 */
@Entity
@Table(name = "parking_lots",
    indexes = {
        @Index(name = "idx_city",       columnList = "city"),
        @Index(name = "idx_manager",    columnList = "managerId"),
        @Index(name = "idx_status",     columnList = "status"),
        @Index(name = "idx_location",   columnList = "latitude, longitude")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class ParkingLot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false)
    private String state;

    @Column(nullable = false)
    private String pincode;

    // GPS coordinates for Haversine proximity search
    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(nullable = false)
    private Integer totalSpots;

    @Column(nullable = false)
    private Integer availableSpots;

    // Foreign key to auth-service User (MANAGER role)
    @Column(nullable = false)
    private Long managerId;

    // Manager can toggle open/closed (e.g., for maintenance)
    @Column(nullable = false)
    @Builder.Default
    private Boolean isOpen = true;

    // Operating hours
    private LocalTime openTime;
    private LocalTime closeTime;

    // Optional lot image URL (AWS S3 or Base64)
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String imageUrl;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String description;

    // Price per hour displayed at lot level (spots can override)
    @Column(nullable = false)
    private Double pricePerHour;

    // Admin approval state
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private LotStatus status = LotStatus.PENDING;

    // Admin rejection reason
    private String rejectionReason;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}