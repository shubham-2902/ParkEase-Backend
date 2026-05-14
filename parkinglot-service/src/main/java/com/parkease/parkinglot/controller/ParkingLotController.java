package com.parkease.parkinglot.controller;

import com.parkease.parkinglot.dto.request.*;
import com.parkease.parkinglot.dto.response.ParkingLotResponse;
import com.parkease.parkinglot.enums.LotStatus;
import com.parkease.parkinglot.service.ParkingLotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * ParkingLot REST Controller
 * Base URL: /api/v1/lots
 *
 * User context (userId, role) injected by API Gateway
 * as X-User-Id and X-User-Role headers.
 */
@RestController
@RequestMapping("/api/v1/lots")
@Tag(name = "Parking Lots", description = "Parking lot management and discovery")
public class ParkingLotController {

    private static final Logger logger =
        LoggerFactory.getLogger(ParkingLotController.class);

    @Autowired
    private ParkingLotService parkingLotService;

    // ── POST /api/v1/lots — Create lot (MANAGER) ──────────────────
    @PostMapping
    @Operation(summary = "Create a new parking lot (Manager only)")
    public ResponseEntity<ParkingLotResponse> createLot(
            @Valid @RequestBody CreateParkingLotRequest request,
            @RequestHeader("X-User-Id")   Long managerId,
            @RequestHeader("X-User-Role") String role) {

        if (!"MANAGER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        logger.info("Create lot request by manager: {}", managerId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(parkingLotService.createLot(request, managerId));
    }

    // ── GET /api/v1/lots/{id} — Get lot by ID (PUBLIC) ───────────
    @GetMapping("/{id}")
    @Operation(summary = "Get parking lot by ID")
    public ResponseEntity<ParkingLotResponse> getLotById(
            @PathVariable Long id) {
        return ResponseEntity.ok(parkingLotService.getLotById(id));
    }

    // ── GET /api/v1/lots/city/{city} — Search by city (PUBLIC) ───
    @GetMapping("/city/{city}")
    @Operation(summary = "Get approved lots by city")
    public ResponseEntity<List<ParkingLotResponse>> getLotsByCity(
            @PathVariable String city) {
        return ResponseEntity.ok(parkingLotService.getLotsByCity(city));
    }

    // ── GET /api/v1/lots/nearby — Geo-proximity search (PUBLIC) ──
    @GetMapping("/nearby")
    @Operation(summary = "Find nearby lots using GPS coordinates (Haversine)")
    public ResponseEntity<List<ParkingLotResponse>> getNearbyLots(
            @RequestParam double latitude,
            @RequestParam double longitude,
            @RequestParam(defaultValue = "10.0") double radiusKm) {

        logger.info("Nearby search: lat={}, lon={}, radius={}km",
                latitude, longitude, radiusKm);
        return ResponseEntity.ok(
                parkingLotService.getNearbyLots(latitude, longitude, radiusKm));
    }

    // ── GET /api/v1/lots/search — Search by keyword (PUBLIC) ─────
    @GetMapping("/search")
    @Operation(summary = "Search lots by name, address, or city keyword")
    public ResponseEntity<List<ParkingLotResponse>> searchLots(
            @RequestParam String keyword) {
        return ResponseEntity.ok(parkingLotService.searchLots(keyword));
    }

    // ── GET /api/v1/lots — All approved lots (PUBLIC) ────────────
    @GetMapping
    @Operation(summary = "Get all approved and open parking lots")
    public ResponseEntity<List<ParkingLotResponse>> getAllApprovedLots() {
        return ResponseEntity.ok(parkingLotService.getAllApprovedLots());
    }

    // ── GET /api/v1/lots/manager — Manager's lots ─────────────────
    @GetMapping("/manager")
    @Operation(summary = "Get all lots owned by current manager")
    public ResponseEntity<List<ParkingLotResponse>> getMyLots(
            @RequestHeader("X-User-Id") Long managerId) {
        return ResponseEntity.ok(parkingLotService.getLotsByManager(managerId));
    }

    // ── PUT /api/v1/lots/{id} — Update lot (MANAGER) ─────────────
    @PutMapping("/{id}")
    @Operation(summary = "Update parking lot details (Manager only)")
    public ResponseEntity<ParkingLotResponse> updateLot(
            @PathVariable Long id,
            @Valid @RequestBody UpdateParkingLotRequest request,
            @RequestHeader("X-User-Id") Long managerId) {

        return ResponseEntity.ok(
                parkingLotService.updateLot(id, request, managerId));
    }

    // ── PUT /api/v1/lots/{id}/toggle — Toggle open/closed ────────
    @PutMapping("/{id}/toggle")
    @Operation(summary = "Toggle lot open/closed status (Manager only)")
    public ResponseEntity<ParkingLotResponse> toggleLot(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long managerId) {

        return ResponseEntity.ok(parkingLotService.toggleOpen(id, managerId));
    }

    // ── DELETE /api/v1/lots/{id} — Delete lot (MANAGER) ──────────
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a parking lot (Manager only)")
    public ResponseEntity<Map<String, String>> deleteLot(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long managerId) {

        parkingLotService.deleteLot(id, managerId);
        return ResponseEntity.ok(Map.of("message", "Lot deleted successfully"));
    }

    // ══ ADMIN ENDPOINTS ══════════════════════════════════════════

    // ── PUT /api/v1/lots/{id}/approve — Admin approve ─────────────
    @PutMapping("/{id}/approve")
    @Operation(summary = "Approve a parking lot (Admin only)")
    public ResponseEntity<ParkingLotResponse> approveLot(
            @PathVariable Long id,
            @RequestHeader("X-User-Role") String role,
            @RequestBody(required = false) Map<String, String> body) {

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        String note = body != null ? body.get("note") : null;
        return ResponseEntity.ok(parkingLotService.approveLot(id, note));
    }

    // ── PUT /api/v1/lots/{id}/reject — Admin reject ───────────────
    @PutMapping("/{id}/reject")
    @Operation(summary = "Reject a parking lot (Admin only)")
    public ResponseEntity<ParkingLotResponse> rejectLot(
            @PathVariable Long id,
            @RequestHeader("X-User-Role") String role,
            @RequestBody Map<String, String> body) {

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(
                parkingLotService.rejectLot(id, body.get("reason")));
    }

    // ── PUT /api/v1/lots/{id}/suspend — Admin suspend ─────────────
    @PutMapping("/{id}/suspend")
    @Operation(summary = "Suspend a parking lot (Admin only)")
    public ResponseEntity<ParkingLotResponse> suspendLot(
            @PathVariable Long id,
            @RequestHeader("X-User-Role") String role) {

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(parkingLotService.suspendLot(id));
    }

    // ── GET /api/v1/lots/admin/all — All lots (ADMIN) ─────────────
    @GetMapping("/admin/all")
    @Operation(summary = "Get all lots regardless of status (Admin only)")
    public ResponseEntity<List<ParkingLotResponse>> getAllLots(
            @RequestHeader("X-User-Role") String role) {

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(parkingLotService.getAllLots());
    }

    // ── GET /api/v1/lots/admin/status — Filter by status (ADMIN) ─
    @GetMapping("/admin/status")
    @Operation(summary = "Get lots by status (Admin only)")
    public ResponseEntity<List<ParkingLotResponse>> getLotsByStatus(
            @RequestParam LotStatus status,
            @RequestHeader("X-User-Role") String role) {

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(parkingLotService.getLotsByStatus(status));
    }

    // ══ INTERNAL ENDPOINTS (called by booking-service via Feign) ══

    // ── PUT /api/v1/lots/{id}/decrement — Decrement spots ─────────
    @PutMapping("/{id}/decrement")
    @Operation(summary = "Decrement available spots (Internal use by booking-service)")
    public ResponseEntity<Map<String, String>> decrementSpots(
            @PathVariable Long id) {

        parkingLotService.decrementAvailableSpots(id);
        return ResponseEntity.ok(Map.of("message", "Available spots decremented"));
    }

    // ── PUT /api/v1/lots/{id}/increment — Increment spots ─────────
    @PutMapping("/{id}/increment")
    @Operation(summary = "Increment available spots (Internal use by booking-service)")
    public ResponseEntity<Map<String, String>> incrementSpots(
            @PathVariable Long id) {

        parkingLotService.incrementAvailableSpots(id);
        return ResponseEntity.ok(Map.of("message", "Available spots incremented"));
    }
}