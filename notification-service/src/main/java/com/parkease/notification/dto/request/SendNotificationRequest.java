package com.parkease.notification.dto.request;

import com.parkease.notification.enums.NotificationChannel;
import com.parkease.notification.enums.NotificationType;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;

@Data
public class SendNotificationRequest {

    // Single recipient OR list for bulk
    private Long         recipientId;
    private List<Long>   recipientIds;   // For bulk broadcast

    @NotNull(message = "Type is required")
    private NotificationType type;

    @NotBlank(message = "Title is required")
    @Size(max = 100)
    private String title;

    @NotBlank(message = "Message is required")
    @Size(max = 1000)
    private String message;

    @NotNull(message = "Channel is required")
    private NotificationChannel channel;

    private Long   relatedId;
    private String relatedType;

    // For email channel
    private String recipientEmail;

    // For SMS channel
    private String recipientPhone;
}