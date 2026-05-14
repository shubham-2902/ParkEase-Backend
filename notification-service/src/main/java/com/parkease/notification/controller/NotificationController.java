package com.parkease.notification.controller;

import com.parkease.notification.dto.request.SendNotificationRequest;
import com.parkease.notification.dto.response.NotificationResponse;
import com.parkease.notification.service.NotificationService;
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
 * Notification REST Controller
 * Base URL: /api/v1/notifications
 *
 * Driver  : view, read, mark-as-read own notifications
 * Admin   : view all, send bulk broadcast
 * Internal: RabbitMQ consumers auto-create notifications
 */
@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications",
     description = "In-app notification management")
public class NotificationController {

    private static final Logger logger =
        LoggerFactory.getLogger(NotificationController.class);

    @Autowired
    private NotificationService notificationService;

    // ── POST /send — Manual notification (Admin) ──────────────────
    @PostMapping("/send")
    @Operation(summary = "Send a manual notification (Admin only)")
    public ResponseEntity<NotificationResponse> sendNotification(
            @Valid @RequestBody SendNotificationRequest request,
            @RequestHeader("X-User-Role") String role) {

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(notificationService.sendNotification(request));
    }

    // ── POST /broadcast — Bulk broadcast (Admin) ──────────────────
    @PostMapping("/broadcast")
    @Operation(summary = "Send bulk notification to multiple users " +
                         "(Admin only)")
    public ResponseEntity<List<NotificationResponse>> broadcast(
            @Valid @RequestBody SendNotificationRequest request,
            @RequestHeader("X-User-Role") String role) {

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        logger.info("Admin broadcast to {} recipients",
            request.getRecipientIds() != null
                ? request.getRecipientIds().size() : 0);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(notificationService.sendBulkNotification(request));
    }

    // ── GET /my — My notifications ────────────────────────────────
    @GetMapping("/my")
    @Operation(summary = "Get all notifications for current user")
    public ResponseEntity<List<NotificationResponse>> getMyNotifications(
            @RequestHeader("X-User-Id") Long userId) {

        return ResponseEntity.ok(
                notificationService.getNotificationsByRecipient(userId));
    }

    // ── GET /my/unread — Unread notifications ─────────────────────
    @GetMapping("/my/unread")
    @Operation(summary = "Get unread notifications for current user")
    public ResponseEntity<List<NotificationResponse>> getUnread(
            @RequestHeader("X-User-Id") Long userId) {

        return ResponseEntity.ok(
                notificationService.getUnreadNotifications(userId));
    }

    // ── GET /my/unread/count — Badge count ────────────────────────
    @GetMapping("/my/unread/count")
    @Operation(summary = "Get unread notification count (bell badge)")
    public ResponseEntity<Map<String, Long>> getUnreadCount(
            @RequestHeader("X-User-Id") Long userId) {

        return ResponseEntity.ok(
            Map.of("unreadCount",
                notificationService.getUnreadCount(userId)));
    }

    // ── PUT /my/{id}/read — Mark as read ──────────────────────────
    @PutMapping("/my/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public ResponseEntity<Map<String, String>> markAsRead(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {

        notificationService.markAsRead(id, userId);
        return ResponseEntity.ok(
            Map.of("message", "Notification marked as read"));
    }

    // ── PUT /my/read-all — Mark all as read ───────────────────────
    @PutMapping("/my/read-all")
    @Operation(summary = "Mark all notifications as read")
    public ResponseEntity<Map<String, String>> markAllAsRead(
            @RequestHeader("X-User-Id") Long userId) {

        notificationService.markAllAsRead(userId);
        return ResponseEntity.ok(
            Map.of("message", "All notifications marked as read"));
    }

    // ── DELETE /{id} — Delete notification ────────────────────────
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a notification")
    public ResponseEntity<Map<String, String>> deleteNotification(
            @PathVariable Long id) {

        notificationService.deleteNotification(id);
        return ResponseEntity.ok(
            Map.of("message", "Notification deleted"));
    }

    // ── GET /all — All notifications (Admin) ──────────────────────
    @GetMapping("/all")
    @Operation(summary = "Get all notifications (Admin only)")
    public ResponseEntity<List<NotificationResponse>> getAllNotifications(
            @RequestHeader("X-User-Role") String role) {

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(
                notificationService.getAllNotifications());
    }
}