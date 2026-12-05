package com._Blog.app.notification.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com._Blog.app.notification.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipientIdOrderByCreatedAtDesc(Long recipientId);

    List<Notification> findByRecipientIdAndIsReadFalseOrderByCreatedAtDesc(Long recipientId);

    List<Notification> findByRecipientIdAndActorIdAndRelatedPostIdAndTypeOrderByCreatedAtDesc(
            Long recipientId, Long actorId, Long relatedPostId, String type);

    List<Notification> findByRecipientIdAndActorIdAndTypeOrderByCreatedAtDesc(
            Long recipientId, Long actorId, String type);

    List<Notification> findByRelatedPostId(Long relatedPostId);

    List<Notification> findByActorId(Long actorId);

    long countByRecipientIdAndIsReadFalse(Long recipientId);

    @Modifying
    @Query("update Notification n set n.isRead = true where n.recipient.id = :recipientId and n.isRead = false")
    int markAllAsReadByRecipientId(@Param("recipientId") Long recipientId);
}