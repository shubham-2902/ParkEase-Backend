package com.parkease.auth.enums;

/**
 * User roles for RBAC (Role-Based Access Control)
 * DRIVER   → Can search lots, make bookings, pay
 * MANAGER  → Can create/manage lots and spots
 * ADMIN    → Full platform control
 */
public enum Role {
    DRIVER,
    MANAGER,
    ADMIN
}