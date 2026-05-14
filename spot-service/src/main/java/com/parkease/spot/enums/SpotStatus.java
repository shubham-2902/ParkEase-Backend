package com.parkease.spot.enums;

/**
 * SpotStatus — lifecycle of a parking spot.
 *
 * AVAILABLE  → Spot is free and can be booked
 * RESERVED   → Spot is booked but driver hasn't arrived yet
 * OCCUPIED   → Driver has checked in, spot is in active use
 * MAINTENANCE→ Spot temporarily taken out of service by manager
 */
public enum SpotStatus {
    AVAILABLE,
    RESERVED,
    OCCUPIED,
    MAINTENANCE
}