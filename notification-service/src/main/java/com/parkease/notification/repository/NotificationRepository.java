package com.parkease.notification.repository;

import com.parkease.notification.entity.Notification;
import com.parkease.notification.enums.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    // All notifications for a user (newest first)
    List<Notification> findByRecipientIdOrderBySentAtDesc(Long recipientId);

    // Unread notifications for a user
    List<Notification> findByRecipientIdAndIsReadFalse(Long recipientId);

    // Count unread notifications (for badge)
    Long countByRecipientIdAndIsReadFalse(Long recipientId);

    // Notifications by type
    List<Notification> findByType(NotificationType type);

    // Notifications by related entity (e.g. all for booking #5)
    List<Notification> findByRelatedIdAndRelatedType(
            Long relatedId, String relatedType);

    // Mark single notification as read
    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true " +
           "WHERE n.id = :id AND n.recipientId = :recipientId")
    int markAsRead(@Param("id")          Long id,
                   @Param("recipientId") Long recipientId);

    // Mark ALL notifications as read for a user
    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true " +
           "WHERE n.recipientId = :recipientId AND n.isRead = false")
    int markAllAsRead(@Param("recipientId") Long recipientId);

    // All notifications (admin)
    List<Notification> findAllByOrderBySentAtDesc();
}