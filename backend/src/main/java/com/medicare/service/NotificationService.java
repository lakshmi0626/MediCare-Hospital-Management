package com.medicare.service;

import com.medicare.dto.OperationsDtos.NotificationDto;
import com.medicare.entity.Notification;
import com.medicare.entity.User;
import com.medicare.exception.BadRequestException;
import com.medicare.exception.ForbiddenException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {
    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public void notifyUser(User user, String title, String message, String type, String linkPath) {
        if (user == null || title == null || title.isBlank() || message == null || message.isBlank()) {
            return;
        }
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(truncate(title.trim(), 180));
        n.setMessage(truncate(message.trim(), 1000));
        n.setType(truncate(type != null && !type.isBlank() ? type.trim().toUpperCase() : "INFO", 40));
        n.setLinkPath(normalizeInternalLink(linkPath));
        notificationRepository.save(n);
    }

    public List<NotificationDto> getUserNotifications(Long userId) {
        requirePositiveUserId(userId);
        return notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(n -> new NotificationDto(n.getId(), n.getTitle(), n.getMessage(), n.getType(), n.isReadFlag(), n.getLinkPath(), n.getCreatedAt()))
                .toList();
    }

    public long getUnreadCount(Long userId) {
        requirePositiveUserId(userId);
        return notificationRepository.countByUserIdAndReadFlagFalse(userId);
    }

    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        if (notificationId == null || notificationId <= 0) {
            throw new BadRequestException("Notification ID must be a positive integer");
        }
        requirePositiveUserId(userId);
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!n.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Cannot access another user's notification");
        }
        if (!n.isReadFlag()) {
            n.setReadFlag(true);
            notificationRepository.save(n);
        }
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        requirePositiveUserId(userId);
        List<Notification> unread = notificationRepository.findByUserIdAndReadFlagFalse(userId);
        if (unread.isEmpty()) {
            return;
        }
        unread.forEach(n -> n.setReadFlag(true));
        notificationRepository.saveAll(unread);
    }

    private void requirePositiveUserId(Long userId) {
        if (userId == null || userId <= 0) {
            throw new BadRequestException("User ID must be a positive integer");
        }
    }

    private String normalizeInternalLink(String linkPath) {
        if (linkPath == null || linkPath.isBlank()) return null;
        String normalized = linkPath.trim();
        if (!normalized.startsWith("/") || normalized.startsWith("//")
                || normalized.contains("\\") || normalized.chars().anyMatch(Character::isISOControl)) {
            return null;
        }
        return truncate(normalized, 255);
    }

    private String truncate(String value, int maxLen) {
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}
