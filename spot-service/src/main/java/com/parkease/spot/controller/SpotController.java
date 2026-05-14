package com.parkease.spot.controller;

import com.parkease.spot.dto.request.*;
import com.parkease.spot.dto.response.SpotResponse;
import com.parkease.spot.enums.SpotStatus;
import com.parkease.spot.enums.SpotType;
import com.parkease.spot.enums.VehicleType;
import com.parkease.spot.service.SpotService;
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
 * Spot REST Controller
 * Base URL: /api/v1/spots
 *
 * Public  : GET endpoints (view spots, availability)
 * Manager : POST (create/bulk), PUT (update), DELETE
 * Internal: PUT /reserve, /occupy, /release (called by booking-service)
 */
@RestController
@RequestMapping("/api/v1/spots")
@Tag(name = "Parking Spots", description = "Parking spot management and availability")
public class SpotController {

    private static final Logger logger =
        LoggerFactory.getLogger(SpotController.class);

    @Autowired
    private SpotService spotService;

    // ── POST /api/v1/spots — Create single spot ───────────────────
    @PostMapping
    @Operation(summary = "Create a single parking spot (Manager only)")
    public ResponseEntity<SpotResponse> createSpot(
            @Valid @RequestBody CreateSpotRequest request,
            @RequestHeader("X-User-Role") String role) {

        if (!"MANAGER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(spotService.createSpot(request));
    }

    // ── POST /api/v1/spots/bulk — Bulk create spots ───────────────
    @PostMapping("/bulk")
    @Operation(summary = "Bulk create parking spots (Manager only)")
    public ResponseEntity<List<SpotResponse>> createBulkSpots(
            @Valid @RequestBody BulkCreateSpotRequest request,
            @RequestHeader("X-User-Role") String role) {

        if (!"MANAGER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        logger.info("Bulk create spots in lot: {}", request.getLotId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(spotService.createBulkSpots(request));
    }

    // ── GET /api/v1/spots/{id} — Get by ID ───────────────────────
    @GetMapping("/{id}")
    @Operation(summary = "Get spot by ID")
    public ResponseEntity<SpotResponse> getSpotById(@PathVariable Long id) {
        return ResponseEntity.ok(spotService.getSpotById(id));
    }

    // ── GET /api/v1/spots/lot/{lotId} — All spots in a lot ────────
    @GetMapping("/lot/{lotId}")
    @Operation(summary = "Get all spots in a parking lot")
    public ResponseEntity<List<SpotResponse>> getSpotsByLot(
            @PathVariable Long lotId) {
        return ResponseEntity.ok(spotService.getSpotsByLot(lotId));
    }

    // ── GET /api/v1/spots/lot/{lotId}/available — Available spots ─
    @GetMapping("/lot/{lotId}/available")
    @Operation(summary = "Get all available spots in a lot")
    public ResponseEntity<List<SpotResponse>> getAvailableSpots(
            @PathVariable Long lotId) {
        return ResponseEntity.ok(spotService.getAvailableSpots(lotId));
    }

    // ── GET /api/v1/spots/lot/{lotId}/type — Filter by spot type ──
    @GetMapping("/lot/{lotId}/type")
    @Operation(summary = "Get spots by spot type in a lot")
    public ResponseEntity<List<SpotResponse>> getSpotsByType(
            @PathVariable Long lotId,
            @RequestParam SpotType spotType) {
        return ResponseEntity.ok(spotService.getSpotsByType(lotId, spotType));
    }

    // ── GET /api/v1/spots/lot/{lotId}/vehicle — Filter by vehicle ─
    @GetMapping("/lot/{lotId}/vehicle")
    @Operation(summary = "Get spots by vehicle type in a lot")
    public ResponseEntity<List<SpotResponse>> getSpotsByVehicleType(
            @PathVariable Long lotId,
            @RequestParam VehicleType vehicleType) {
        return ResponseEntity.ok(
                spotService.getSpotsByVehicleType(lotId, vehicleType));
    }

    // ── GET /api/v1/spots/lot/{lotId}/ev — EV spots ───────────────
    @GetMapping("/lot/{lotId}/ev")
    @Operation(summary = "Get EV charging spots in a lot")
    public ResponseEntity<List<SpotResponse>> getEVSpots(
            @PathVariable Long lotId) {
        return ResponseEntity.ok(spotService.getEVSpots(lotId));
    }

    // ── GET /api/v1/spots/lot/{lotId}/handicapped ─────────────────
    @GetMapping("/lot/{lotId}/handicapped")
    @Operation(summary = "Get handicapped accessible spots in a lot")
    public ResponseEntity<List<SpotResponse>> getHandicappedSpots(
            @PathVariable Long lotId) {
        return ResponseEntity.ok(spotService.getHandicappedSpots(lotId));
    }

    // ── GET /api/v1/spots/lot/{lotId}/floor — Filter by floor ─────
    @GetMapping("/lot/{lotId}/floor")
    @Operation(summary = "Get spots on a specific floor")
    public ResponseEntity<List<SpotResponse>> getSpotsByFloor(
            @PathVariable Long lotId,
            @RequestParam Integer floor) {
        return ResponseEntity.ok(spotService.getSpotsByFloor(lotId, floor));
    }

    // ── GET /api/v1/spots/lot/{lotId}/filter — Multi-filter ───────
    @GetMapping("/lot/{lotId}/filter")
    @Operation(summary = "Filter spots by multiple criteria")
    public ResponseEntity<List<SpotResponse>> filterSpots(
            @PathVariable Long lotId,
            @RequestParam(required = false) SpotStatus    status,
            @RequestParam(required = false) SpotType      spotType,
            @RequestParam(required = false) VehicleType   vehicleType,
            @RequestParam(required = false) Boolean       isEV,
            @RequestParam(required = false) Boolean       isHandicapped) {

        return ResponseEntity.ok(spotService.filterSpots(
                lotId, status, spotType, vehicleType, isEV, isHandicapped));
    }

    // ── GET /api/v1/spots/lot/{lotId}/count — Count available ─────
    @GetMapping("/lot/{lotId}/count")
    @Operation(summary = "Count available spots in a lot")
    public ResponseEntity<Map<String, Long>> countAvailableSpots(
            @PathVariable Long lotId) {
        return ResponseEntity.ok(Map.of(
            "availableSpots", spotService.countAvailableSpots(lotId),
            "totalSpots",     spotService.countTotalSpots(lotId)
        ));
    }

    // ── PUT /api/v1/spots/{id} — Update spot ──────────────────────
    @PutMapping("/{id}")
    @Operation(summary = "Update spot details (Manager only)")
    public ResponseEntity<SpotResponse> updateSpot(
            @PathVariable Long id,
            @Valid @RequestBody UpdateSpotRequest request,
            @RequestHeader("X-User-Role") String role) {

        if (!"MANAGER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(spotService.updateSpot(id, request));
    }

    // ── DELETE /api/v1/spots/{id} — Delete spot ───────────────────
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a spot (Manager only)")
    public ResponseEntity<Map<String, String>> deleteSpot(
            @PathVariable Long id,
            @RequestHeader("X-User-Role") String role) {

        if (!"MANAGER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        spotService.deleteSpot(id);
        return ResponseEntity.ok(Map.of("message", "Spot deleted successfully"));
    }

    // ══ INTERNAL ENDPOINTS (called by booking-service via Feign) ══

    // ── PUT /api/v1/spots/{id}/reserve — AVAILABLE → RESERVED ─────
    @PutMapping("/{id}/reserve")
    @Operation(summary = "Reserve a spot (Internal — booking-service only)")
    public ResponseEntity<SpotResponse> reserveSpot(
            @PathVariable Long id,
            @RequestParam Long bookingId) {

        logger.info("Reserve request for spot {} booking {}", id, bookingId);
        return ResponseEntity.ok(spotService.reserveSpot(id, bookingId));
    }

    // ── PUT /api/v1/spots/{id}/occupy — RESERVED → OCCUPIED ───────
    @PutMapping("/{id}/occupy")
    @Operation(summary = "Occupy a spot on check-in (Internal — booking-service only)")
    public ResponseEntity<SpotResponse> occupySpot(
            @PathVariable Long id,
            @RequestParam Long bookingId) {

        logger.info("Occupy request for spot {} booking {}", id, bookingId);
        return ResponseEntity.ok(spotService.occupySpot(id, bookingId));
    }

    // ── PUT /api/v1/spots/{id}/release — * → AVAILABLE ────────────
    @PutMapping("/{id}/release")
    @Operation(summary = "Release a spot on checkout/cancel (Internal — booking-service only)")
    public ResponseEntity<SpotResponse> releaseSpot(@PathVariable Long id) {

        logger.info("Release request for spot {}", id);
        return ResponseEntity.ok(spotService.releaseSpot(id));
    }

    // ── PUT /api/v1/spots/{id}/maintenance — Set maintenance ──────
    @PutMapping("/{id}/maintenance")
    @Operation(summary = "Set spot to maintenance mode (Manager only)")
    public ResponseEntity<SpotResponse> setMaintenance(
            @PathVariable Long id,
            @RequestHeader("X-User-Role") String role) {

        if (!"MANAGER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(spotService.setMaintenance(id));
    }
}