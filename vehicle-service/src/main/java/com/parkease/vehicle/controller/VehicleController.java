package com.parkease.vehicle.controller;

import com.parkease.vehicle.dto.request.*;
import com.parkease.vehicle.dto.response.VehicleResponse;
import com.parkease.vehicle.enums.VehicleType;
import com.parkease.vehicle.service.VehicleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Vehicle REST Controller
 * Base URL: /api/v1/vehicles
 *
 * Driver endpoints : register, view, update, delete own vehicles
 * Admin endpoints  : view all vehicles, filter by type
 * Internal endpoints: /type, /is-ev called by booking-service via Feign
 */
@RestController
@RequestMapping("/api/v1/vehicles")
@Tag(name = "Vehicles",
     description = "Vehicle registration and management")
public class VehicleController {

    private static final Logger logger =
        LoggerFactory.getLogger(VehicleController.class);

    @Autowired
    private VehicleService vehicleService;

    // ── POST /api/v1/vehicles — Register vehicle ──────────────────
    @PostMapping
    @PreAuthorize("hasRole('DRIVER')")
    @Operation(summary = "Register a new vehicle (Driver only)")
    public ResponseEntity<VehicleResponse> registerVehicle(
            @Valid @RequestBody RegisterVehicleRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        logger.info("Vehicle registration request from driver: {}", userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(vehicleService.registerVehicle(request, userId));
    }

    // ── GET /api/v1/vehicles/{id} — Get by ID ────────────────────
    @GetMapping("/{id}")
    @Operation(summary = "Get vehicle by ID")
    public ResponseEntity<VehicleResponse> getVehicleById(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(vehicleService.getVehicleById(id, userId));
    }

    // ── GET /api/v1/vehicles/plate/{plate} — Get by plate ─────────
    @GetMapping("/plate/{plate}")
    @Operation(summary = "Get vehicle by license plate")
    public ResponseEntity<VehicleResponse> getVehicleByPlate(
            @PathVariable String plate,
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(vehicleService.getVehicleByPlate(plate, userId));
    }

    // ── GET /api/v1/vehicles/my — My active vehicles ──────────────
    @GetMapping("/my")
    @Operation(summary = "Get all active vehicles for current driver")
    public ResponseEntity<List<VehicleResponse>> getMyVehicles(
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(
                vehicleService.getActiveVehiclesByOwner(userId));
    }

    // ── GET /api/v1/vehicles/my/count — Count my vehicles ─────────
    @GetMapping("/my/count")
    @Operation(summary = "Get count of active vehicles for current driver")
    public ResponseEntity<Map<String, Long>> countMyVehicles(
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(
            Map.of("count", vehicleService.countVehiclesByOwner(userId)));
    }

    // ── GET /api/v1/vehicles/owner/{ownerId} — By owner (Admin) ───
    @GetMapping("/owner/{ownerId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all vehicles by owner ID (Admin only)")
    public ResponseEntity<List<VehicleResponse>> getVehiclesByOwner(
            @PathVariable Long ownerId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        return ResponseEntity.ok(vehicleService.getVehiclesByOwner(ownerId));
    }

    // ── PUT /api/v1/vehicles/{id} — Update vehicle ────────────────
    @PutMapping("/{id}")
    @Operation(summary = "Update vehicle details")
    public ResponseEntity<VehicleResponse> updateVehicle(
            @PathVariable Long id,
            @Valid @RequestBody UpdateVehicleRequest request,
            @RequestHeader("X-User-Id") Long userId) {

        return ResponseEntity.ok(
                vehicleService.updateVehicle(id, request, userId));
    }

    // ── PUT /api/v1/vehicles/{id}/ev — Mark as EV ─────────────────
    @PutMapping("/{id}/ev")
    @Operation(summary = "Mark vehicle as Electric Vehicle (EV)")
    public ResponseEntity<VehicleResponse> markAsEV(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {

        return ResponseEntity.ok(vehicleService.markAsEV(id, userId));
    }

    // ── DELETE /api/v1/vehicles/{id} — Soft delete ────────────────
    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate a vehicle (soft delete)")
    public ResponseEntity<Map<String, String>> deleteVehicle(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {

        vehicleService.deleteVehicle(id, userId);
        return ResponseEntity.ok(
            Map.of("message", "Vehicle deactivated successfully"));
    }

    // ══ ADMIN ENDPOINTS ══════════════════════════════════════════

    // ── GET /api/v1/vehicles/all — All vehicles ───────────────────
    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all registered vehicles (Admin only)")
    public ResponseEntity<List<VehicleResponse>> getAllVehicles(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        return ResponseEntity.ok(vehicleService.getAllVehicles());
    }

    // ── GET /api/v1/vehicles/type — Filter by type ────────────────
    @GetMapping("/type")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get vehicles by type (Admin only)")
    public ResponseEntity<List<VehicleResponse>> getVehiclesByType(
            @RequestParam VehicleType vehicleType,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        return ResponseEntity.ok(
                vehicleService.getVehiclesByType(vehicleType));
    }

    // ── GET /api/v1/vehicles/ev — All EV vehicles (Admin) ─────────
    @GetMapping("/ev/all")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all EV vehicles (Admin only)")
    public ResponseEntity<List<VehicleResponse>> getAllEVVehicles(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        return ResponseEntity.ok(vehicleService.getAllEVVehicles());
    }

    // ══ INTERNAL ENDPOINTS (called by booking-service via Feign) ══

    // ── GET /api/v1/vehicles/{id}/type ────────────────────────────
    @GetMapping("/{id}/type")
    @Operation(summary = "Get vehicle type by ID (Internal - booking-service)")
    public ResponseEntity<Map<String, String>> getVehicleType(
            @PathVariable Long id) {
        return ResponseEntity.ok(
            Map.of("vehicleType", vehicleService.getVehicleType(id)));
    }

    // ── GET /api/v1/vehicles/{id}/is-ev ──────────────────────────
    @GetMapping("/{id}/is-ev")
    @Operation(summary = "Check if vehicle is EV (Internal - booking-service)")
    public ResponseEntity<Map<String, Boolean>> isEVVehicle(
            @PathVariable Long id) {
        return ResponseEntity.ok(
            Map.of("isEV", vehicleService.isEVVehicle(id)));
    }
}