package com.smartrecruitment.notification.repository;

import com.smartrecruitment.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByCompanyIdOrderByCreatedAtDesc(Long companyId);
    List<Notification> findByRecipientIdOrderByCreatedAtDesc(Long recipientId);
    long countByRecipientIdAndReadFlagFalse(Long recipientId);
}
