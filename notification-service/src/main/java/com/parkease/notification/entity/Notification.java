package com.parkease.notification.entity;

import com.parkease.notification.enums.NotificationChannel;
import com.parkease.notification.enums.NotificationType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Notification Entity — one record per notification sent.
 *
 * Stores all notifications for:
 * - Read/unread badge count on frontend
 * - Notification history in driver dashboard
 * - Audit trail for support queries
 */
@Entity
@Table(
    name = "notifications",
    indexes = {
        @Index(name = "idx_recipient_id", columnList = "recipientId"),
        @Index(name = "idx_is_read",      columnList = "isRead"),
        @Index(name = "idx_type",         columnList = "type"),
        @Index(name = "idx_related_id",   columnList = "relatedId"),
        @Index(name = "idx_sent_at",      columnList = "sentAt")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // FK to auth-service User
    @Column(nullable = false)
    private Long recipientId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationType type;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationChannel channel;

    // Related entity ID (bookingId or paymentId)
    private Long   relatedId;
    private String relatedType; // "BOOKING" or "PAYMENT"

    // Read state for in-app bell icon
    @Column(nullable = false)
    @Builder.Default
    private Boolean isRead = false;

    // Whether email was sent successfully
    @Builder.Default
    private Boolean emailSent = false;

    // Whether SMS was sent successfully
    @Builder.Default
    private Boolean smsSent = false;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime sentAt;
}