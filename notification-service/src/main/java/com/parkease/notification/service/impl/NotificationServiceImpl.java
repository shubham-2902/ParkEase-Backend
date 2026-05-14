package com.parkease.notification.service.impl;

import com.parkease.notification.dto.request.SendNotificationRequest;
import com.parkease.notification.dto.response.NotificationResponse;
import com.parkease.notification.entity.Notification;
import com.parkease.notification.enums.NotificationChannel;
import com.parkease.notification.exception.NotificationNotFoundException;
import com.parkease.notification.repository.NotificationRepository;
import com.parkease.notification.service.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class NotificationServiceImpl implements NotificationService {

    private static final Logger logger =
        LoggerFactory.getLogger(NotificationServiceImpl.class);

    @Autowired private NotificationRepository notificationRepository;
    @Autowired private EmailService            emailService;
    @Autowired private SmsService              smsService;
    @Autowired private com.parkease.notification.feign.client.AuthFeignClient authFeignClient;

    // ── SEND NOTIFICATION ─────────────────────────────────────────
    @Override
    public NotificationResponse sendNotification(
            SendNotificationRequest request) {

        logger.info("Sending {} notification to recipient {}",
            request.getType(), request.getRecipientId());

        // Save in-app notification first (always)
        Notification notification = Notification.builder()
                .recipientId(request.getRecipientId())
                .type(request.getType())
                .title(request.getTitle())
                .message(request.getMessage())
                .channel(request.getChannel())
                .relatedId(request.getRelatedId())
                .relatedType(request.getRelatedType())
                .isRead(false)
                .emailSent(false)
                .smsSent(false)
                .build();

        Notification saved = notificationRepository.save(notification);

        // ── Send via channels based on request ─────────────────────
        boolean emailSent = false;
        boolean smsSent   = false;

        NotificationChannel channel = request.getChannel();

        if ((channel == NotificationChannel.EMAIL
                || channel == NotificationChannel.ALL)
                && request.getRecipientEmail() != null) {
            emailService.sendRichEmail(
                request.getRecipientEmail(),
                request.getTitle(),
                request.getTitle(),
                request.getMessage(),
                request.getRelatedId(),
                request.getRelatedType() != null ? request.getRelatedType() : "SYSTEM"
            );
            emailSent = true; // Assume triggered
        } else if (channel == NotificationChannel.EMAIL || channel == NotificationChannel.ALL) {
            logger.debug("Skipping email for recipient {}: Email address is null", request.getRecipientId());
        }

        if ((channel == NotificationChannel.SMS
                || channel == NotificationChannel.ALL)
                && request.getRecipientPhone() != null) {
            smsService.sendSms(
                request.getRecipientPhone(),
                request.getMessage()
            );
            smsSent = true; // Assume triggered
        } else if (channel == NotificationChannel.SMS || channel == NotificationChannel.ALL) {
            logger.debug("Skipping SMS for recipient {}: Phone number is null", request.getRecipientId());
        }

        // Update sent status
        saved.setEmailSent(emailSent);
        saved.setSmsSent(smsSent);
        notificationRepository.save(saved);

        logger.info("Notification {} saved. emailSent={}, smsSent={}",
            saved.getId(), emailSent, smsSent);

        return mapToResponse(saved);
    }

    // ── BULK NOTIFICATION (Admin Broadcast) ───────────────────────
    @Override
    public List<NotificationResponse> sendBulkNotification(
            SendNotificationRequest request) {

        if (request.getRecipientIds() == null
                || request.getRecipientIds().isEmpty()) {
            throw new IllegalArgumentException(
                "recipientIds list is empty for bulk notification");
        }

        logger.info("Sending bulk notification to {} recipients",
            request.getRecipientIds().size());

        List<NotificationResponse> responses = new ArrayList<>();

        for (Long recipientId : request.getRecipientIds()) {
            // Fetch user info for each recipient to get email/phone
            String email = null;
            String phone = null;
            try {
                logger.debug("Fetching contact info for recipient ID: {}", recipientId);
                com.parkease.notification.feign.dto.UserResponse user = authFeignClient.getUserById(recipientId);
                
                if (user != null) {
                    email = user.getEmail();
                    phone = user.getPhone();
                    logger.debug("Found user info: email={}, phone={}", email, phone);
                } else {
                    logger.warn("Auth service returned null for recipient ID: {}", recipientId);
                }
            } catch (Exception e) {
                logger.error("Failed to fetch user info for recipient {}. Error: {}", 
                    recipientId, e.getMessage());
            }

            SendNotificationRequest singleRequest =
                new SendNotificationRequest();
            singleRequest.setRecipientId(recipientId);
            singleRequest.setRecipientEmail(email);
            singleRequest.setRecipientPhone(phone);
            singleRequest.setType(request.getType());
            singleRequest.setTitle(request.getTitle());
            singleRequest.setMessage(request.getMessage());
            singleRequest.setChannel(request.getChannel());
            singleRequest.setRelatedId(request.getRelatedId());
            singleRequest.setRelatedType(request.getRelatedType());

            responses.add(sendNotification(singleRequest));
        }

        return responses;
    }

    // ── READ OPERATIONS ───────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getNotificationsByRecipient(
            Long recipientId) {
        return notificationRepository
                .findByRecipientIdOrderBySentAtDesc(recipientId)
                .stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getUnreadNotifications(
            Long recipientId) {
        return notificationRepository
                .findByRecipientIdAndIsReadFalse(recipientId)
                .stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Long getUnreadCount(Long recipientId) {
        return notificationRepository
                .countByRecipientIdAndIsReadFalse(recipientId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getAllNotifications() {
        return notificationRepository.findAllByOrderBySentAtDesc()
                .stream().map(this::mapToResponse).toList();
    }

    // ── MARK AS READ ──────────────────────────────────────────────

    @Override
    public void markAsRead(Long notificationId, Long recipientId) {
        int updated = notificationRepository
                .markAsRead(notificationId, recipientId);
        if (updated == 0) {
            throw new NotificationNotFoundException(
                "Notification not found: " + notificationId);
        }
        logger.info("Notification {} marked as read", notificationId);
    }

    @Override
    public void markAllAsRead(Long recipientId) {
        int updated = notificationRepository.markAllAsRead(recipientId);
        logger.info("Marked {} notifications as read for user {}",
            updated, recipientId);
    }

    // ── DELETE ────────────────────────────────────────────────────

    @Override
    public void deleteNotification(Long notificationId) {
        if (!notificationRepository.existsById(notificationId)) {
            throw new NotificationNotFoundException(
                "Notification not found: " + notificationId);
        }
        notificationRepository.deleteById(notificationId);
        logger.info("Notification {} deleted", notificationId);
    }

    // ── PRIVATE HELPERS ───────────────────────────────────────────

    private NotificationResponse mapToResponse(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .recipientId(n.getRecipientId())
                .type(n.getType())
                .title(n.getTitle())
                .message(n.getMessage())
                .channel(n.getChannel())
                .relatedId(n.getRelatedId())
                .relatedType(n.getRelatedType())
                .isRead(n.getIsRead())
                .emailSent(n.getEmailSent())
                .smsSent(n.getSmsSent())
                .sentAt(n.getSentAt())
                .build();
    }
}