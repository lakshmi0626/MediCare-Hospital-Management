package com.medicare.repository;

import com.medicare.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop30ByUserIdOrderByCreatedAtDesc(Long userId);
    List<Notification> findByUserIdAndReadFlagFalse(Long userId);
    long countByUserIdAndReadFlagFalse(Long userId);
}
