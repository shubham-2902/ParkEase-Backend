package com.parkease.analytics.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * OccupancyLog — periodic snapshot of lot occupancy.
 *
 * Written every time a booking event changes lot occupancy:
 * - BOOKING_CREATED → occupiedSpots++
 * - BOOKING_CANCELLED/COMPLETED/EXPIRED → occupiedSpots--
 *
 * Used for:
 * - Real-time occupancy rate = occupiedSpots/totalSpots × 100
 * - Hourly breakdown
 * - Peak hours analysis
 */
@Entity
@Table(
    name = "occupancy_logs",
    indexes = {
        @Index(name = "idx_lot_id",   columnList = "lotId"),
        @Index(name = "idx_snapshot", columnList = "snapshotTime"),
        @Index(name = "idx_hour",     columnList = "hourOfDay")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class OccupancyLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long lotId;

    @Column(nullable = false)
    private Integer totalSpots;

    @Column(nullable = false)
    private Integer occupiedSpots;

    @Column(nullable = false)
    private Integer availableSpots;

    // Computed: (occupiedSpots / totalSpots) × 100
    @Column(nullable = false)
    private Double occupancyRate;

    // Hour of day (0-23) — used for peak hours grouping
    @Column(nullable = false)
    private Integer hourOfDay;

    // Day of week (1=Monday ... 7=Sunday)
    @Column(nullable = false)
    private Integer dayOfWeek;

    // Triggered by event type
    private String triggerEvent;

    @Column(nullable = false)
    private LocalDateTime snapshotTime;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}