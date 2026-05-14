package com.parkease.parkinglot.enums;

/**
 * LotStatus represents the admin approval state of a parking lot.
 *
 * PENDING  → Newly registered, awaiting admin review
 * APPROVED → Admin approved, visible to drivers
 * REJECTED → Admin rejected with feedback
 * SUSPENDED→ Temporarily suspended by admin
 */
public enum LotStatus {
    PENDING,
    APPROVED,
    REJECTED,
    SUSPENDED
}