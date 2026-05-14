package com.parkease.notification.dto.response;

import com.parkease.notification.enums.NotificationChannel;
import com.parkease.notification.enums.NotificationType;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {

    private Long                id;
    private Long                recipientId;
    private NotificationType    type;
    private String              title;
    private String              message;
    private NotificationChannel channel;
    private Long                relatedId;
    private String              relatedType;
    private Boolean             isRead;
    private Boolean             emailSent;
    private Boolean             smsSent;
    private LocalDateTime       sentAt;
}