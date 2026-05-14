package com.parkease.notification.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.parkease.notification.dto.request.SendNotificationRequest;
import com.parkease.notification.dto.response.NotificationResponse;
import com.parkease.notification.enums.NotificationChannel;
import com.parkease.notification.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = NotificationController.class)
@AutoConfigureMockMvc(addFilters = false)
public class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NotificationService notificationService;

    private ObjectMapper objectMapper;
    private NotificationResponse notificationResponse;
    private SendNotificationRequest sendNotificationRequest;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();

        notificationResponse = NotificationResponse.builder()
                .id(1L)
                .recipientId(1L)
                .title("Test Title")
                .message("Test Message")
                .channel(NotificationChannel.IN_APP)
                .isRead(false)
                .build();

        sendNotificationRequest = new SendNotificationRequest();
        sendNotificationRequest.setRecipientId(1L);
        sendNotificationRequest.setTitle("Test Title");
        sendNotificationRequest.setMessage("Test Message");
        sendNotificationRequest.setChannel(NotificationChannel.IN_APP);
        sendNotificationRequest.setType(com.parkease.notification.enums.NotificationType.PLATFORM_BROADCAST);
    }

    @Test
    void sendNotification_AdminRole_ReturnsCreated() throws Exception {
        when(notificationService.sendNotification(any(SendNotificationRequest.class)))
                .thenReturn(notificationResponse);

        mockMvc.perform(post("/api/v1/notifications/send")
                .header("X-User-Role", "ADMIN")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(sendNotificationRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void sendNotification_UserRole_ReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/v1/notifications/send")
                .header("X-User-Role", "USER")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(sendNotificationRequest)))
                .andExpect(status().isForbidden());
    }

    @Test
    void getMyNotifications_ReturnsList() throws Exception {
        when(notificationService.getNotificationsByRecipient(1L))
                .thenReturn(List.of(notificationResponse));

        mockMvc.perform(get("/api/v1/notifications/my")
                .header("X-User-Id", "1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void markAsRead_ReturnsOk() throws Exception {
        mockMvc.perform(put("/api/v1/notifications/my/1/read")
                .header("X-User-Id", "1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }
}
