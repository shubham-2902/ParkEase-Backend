package com.parkease.notification.service;

import com.parkease.notification.dto.request.SendNotificationRequest;
import com.parkease.notification.dto.response.NotificationResponse;

import java.util.List;

public interface NotificationService {

    // Save and send notification
    NotificationResponse sendNotification(SendNotificationRequest request);

    // Bulk broadcast (admin feature)
    List<NotificationResponse> sendBulkNotification(
            SendNotificationRequest request);

    // Read operations
    List<NotificationResponse> getNotificationsByRecipient(Long recipientId);
    List<NotificationResponse> getUnreadNotifications(Long recipientId);
    Long                       getUnreadCount(Long recipientId);
    List<NotificationResponse> getAllNotifications();

    // Mark as read
    void markAsRead(Long notificationId, Long recipientId);
    void markAllAsRead(Long recipientId);

    // Delete
    void deleteNotification(Long notificationId);
}