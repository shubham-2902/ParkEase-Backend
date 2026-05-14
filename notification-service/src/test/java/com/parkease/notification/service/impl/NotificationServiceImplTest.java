package com.parkease.notification.service.impl;

import com.parkease.notification.dto.request.SendNotificationRequest;
import com.parkease.notification.dto.response.NotificationResponse;
import com.parkease.notification.entity.Notification;
import com.parkease.notification.enums.NotificationChannel;
import com.parkease.notification.enums.NotificationType;
import com.parkease.notification.exception.NotificationNotFoundException;
import com.parkease.notification.feign.client.AuthFeignClient;
import com.parkease.notification.feign.dto.UserResponse;
import com.parkease.notification.repository.NotificationRepository;
import com.parkease.notification.service.EmailService;
import com.parkease.notification.service.SmsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationServiceImpl Unit Tests")
class NotificationServiceImplTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private EmailService emailService;
    @Mock private SmsService smsService;
    @Mock private AuthFeignClient authFeignClient;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    private SendNotificationRequest request;
    private Notification notification;

    @BeforeEach
    void setUp() {
        request = new SendNotificationRequest();
        request.setRecipientId(1L);
        request.setRecipientEmail("test@example.com");
        request.setRecipientPhone("1234567890");
        request.setTitle("Test Title");
        request.setMessage("Test Message");
        request.setType(NotificationType.BOOKING_CONFIRMED);
        request.setChannel(NotificationChannel.ALL);

        notification = Notification.builder()
                .id(1L)
                .recipientId(1L)
                .title("Test Title")
                .message("Test Message")
                .channel(NotificationChannel.ALL)
                .isRead(false)
                .build();
    }

    @Test
    @DisplayName("Send Notification - Success (All Channels)")
    void sendNotification_AllChannels_Success() {
        when(notificationRepository.save(any())).thenReturn(notification);
        NotificationResponse response = notificationService.sendNotification(request);
        assertThat(response).isNotNull();
        verify(emailService).sendRichEmail(any(), any(), any(), any(), any(), any());
        verify(smsService).sendSms(any(), any());
    }

    @Test
    @DisplayName("Send Notification - SMS Only")
    void sendNotification_SmsOnly_Success() {
        request.setChannel(NotificationChannel.SMS);
        when(notificationRepository.save(any())).thenReturn(notification);
        notificationService.sendNotification(request);
        verify(emailService, never()).sendRichEmail(any(), any(), any(), any(), any(), any());
        verify(smsService).sendSms(any(), any());
    }

    @Test
    @DisplayName("Send Notification - Skip Email when address null")
    void sendNotification_SkipEmailWhenNull() {
        request.setRecipientEmail(null);
        when(notificationRepository.save(any())).thenReturn(notification);
        notificationService.sendNotification(request);
        verify(emailService, never()).sendRichEmail(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Send Bulk Notification - Success")
    void sendBulkNotification_Success() {
        request.setRecipientIds(List.of(1L, 2L));
        UserResponse user = UserResponse.builder().id(1L).email("user@test.com").phone("111").build();
        when(authFeignClient.getUserById(anyLong())).thenReturn(user);
        when(notificationRepository.save(any())).thenReturn(notification);

        List<NotificationResponse> responses = notificationService.sendBulkNotification(request);
        assertThat(responses).hasSize(2);
    }

    @Test
    @DisplayName("Send Bulk Notification - Empty IDs Throws Exception")
    void sendBulkNotification_EmptyIds_ThrowsException() {
        request.setRecipientIds(Collections.emptyList());
        assertThrows(IllegalArgumentException.class, () -> notificationService.sendBulkNotification(request));
    }

    @Test
    @DisplayName("Send Bulk Notification - Auth Client Failure (Catch block)")
    void sendBulkNotification_AuthFailure_Continues() {
        request.setRecipientIds(List.of(1L));
        when(authFeignClient.getUserById(1L)).thenThrow(new RuntimeException("Auth Down"));
        when(notificationRepository.save(any())).thenReturn(notification);

        List<NotificationResponse> responses = notificationService.sendBulkNotification(request);
        assertThat(responses).hasSize(1);
    }

    @Test
    @DisplayName("Get Unread Count")
    void getUnreadCount_ReturnsValue() {
        when(notificationRepository.countByRecipientIdAndIsReadFalse(1L)).thenReturn(5L);
        assertThat(notificationService.getUnreadCount(1L)).isEqualTo(5L);
    }

    @Test
    @DisplayName("Mark All as Read")
    void markAllAsRead_Success() {
        notificationService.markAllAsRead(1L);
        verify(notificationRepository).markAllAsRead(1L);
    }

    @Test
    @DisplayName("Delete Notification - Not Found")
    void deleteNotification_NotFound_ThrowsException() {
        when(notificationRepository.existsById(1L)).thenReturn(false);
        assertThrows(NotificationNotFoundException.class, () -> notificationService.deleteNotification(1L));
    }
}
