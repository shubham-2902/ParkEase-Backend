package com.parkease.analytics.controller;

import com.parkease.analytics.dto.response.*;
import com.parkease.analytics.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Analytics REST Controller
 * Base URL: /api/v1/analytics
 *
 * Manager endpoints: lot-level occupancy, revenue, reports
 * Admin endpoints:   platform-wide summary
 */
@RestController
@RequestMapping("/api/v1/analytics")
@Tag(name = "Analytics",
     description = "Occupancy, revenue, and platform analytics")
public class AnalyticsController {

    private static final Logger logger =
        LoggerFactory.getLogger(AnalyticsController.class);

    @Autowired
    private AnalyticsService analyticsService;

    // ── GET /occupancy/{lotId} — Real-time occupancy ──────────────
    @GetMapping("/occupancy/{lotId}")
    @Operation(summary = "Get real-time occupancy rate for a lot")
    public ResponseEntity<OccupancyRateResponse> getOccupancyRate(
            @PathVariable Long lotId,
            @RequestHeader("X-User-Role") String role) {

        if (!"MANAGER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(
                analyticsService.getOccupancyRate(lotId));
    }

    // ── GET /occupancy — All lots occupancy (Admin) ───────────────
    @GetMapping("/occupancy")
    @Operation(summary = "Get occupancy for all lots (Admin only)")
    public ResponseEntity<List<OccupancyRateResponse>> getAllOccupancy(
            @RequestHeader("X-User-Role") String role) {

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(
                analyticsService.getAllLotsOccupancy());
    }

    // ── GET /peak-hours/{lotId} — Peak hours ──────────────────────
    @GetMapping("/peak-hours/{lotId}")
    @Operation(summary = "Get top 5 peak hours for a lot")
    public ResponseEntity<List<PeakHourResponse>> getPeakHours(
            @PathVariable Long lotId,
            @RequestHeader("X-User-Role") String role) {

        if (!"MANAGER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(
                analyticsService.getPeakHours(lotId));
    }

    // ── GET /hourly/{lotId} — Hourly breakdown ────────────────────
    @GetMapping("/hourly/{lotId}")
    @Operation(summary = "Get average occupancy for all 24 hours")
    public ResponseEntity<List<PeakHourResponse>> getHourlyBreakdown(
            @PathVariable Long lotId,
            @RequestHeader("X-User-Role") String role) {

        if (!"MANAGER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(
                analyticsService.getHourlyBreakdown(lotId));
    }

    // ── GET /revenue/{lotId} — Revenue report ─────────────────────
    @GetMapping("/revenue/{lotId}")
    @Operation(summary = "Get revenue report for a lot")
    public ResponseEntity<RevenueReportResponse> getRevenue(
            @PathVariable Long lotId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime to,
            @RequestHeader("X-User-Role") String role) {

        if (!"MANAGER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(
                analyticsService.getRevenueByLot(lotId, from, to));
    }

    // ── GET /spot-types/{lotId} — Spot type utilisation ──────────
    @GetMapping("/spot-types/{lotId}")
    @Operation(summary = "Get spot type utilisation for a lot")
    public ResponseEntity<List<SpotTypeUtilisationResponse>>
            getSpotTypeUtilisation(
            @PathVariable Long lotId,
            @RequestHeader("X-User-Role") String role) {

        if (!"MANAGER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(
                analyticsService.getSpotTypeUtilisation(lotId));
    }

    // ── GET /avg-duration/{lotId} — Average duration ──────────────
    @GetMapping("/avg-duration/{lotId}")
    @Operation(summary = "Get average parking duration in minutes")
    public ResponseEntity<?> getAvgDuration(
            @PathVariable Long lotId,
            @RequestHeader("X-User-Role") String role) {

        if (!"MANAGER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(
            java.util.Map.of(
                "lotId",               lotId,
                "avgDurationMinutes",
                analyticsService.getAvgParkingDuration(lotId)
            )
        );
    }

    // ── GET /daily-report/{lotId} — Daily report ──────────────────
    @GetMapping("/daily-report/{lotId}")
    @Operation(summary = "Generate daily occupancy and revenue report")
    public ResponseEntity<DailyReportResponse> getDailyReport(
            @PathVariable Long lotId,
            @RequestParam(defaultValue = "#{T(java.time.LocalDate).now().toString()}")
            String date,
            @RequestHeader("X-User-Role") String role) {

        if (!"MANAGER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(
                analyticsService.generateDailyReport(lotId, date));
    }

    // ── GET /platform — Platform summary (Admin) ──────────────────
    @GetMapping("/platform")
    @Operation(summary = "Get platform-wide analytics (Admin only)")
    public ResponseEntity<PlatformSummaryResponse> getPlatformSummary(
            @RequestHeader("X-User-Role") String role) {

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        logger.info("Generating platform summary for admin");
        return ResponseEntity.ok(
                analyticsService.getPlatformSummary());
    }
}