package com.medicare.service;

import com.medicare.entity.AuditLog;
import com.medicare.repository.AuditLogRepository;
import com.medicare.security.UserPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void log(String action, String entityType, String entityId, String details) {
        AuditLog log = new AuditLog();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            log.setUserId(principal.getId());
            log.setUsername(principal.getUsername());
            log.setUserRole(principal.getRoleName().name());
        } else if (auth != null) {
            log.setUsername(auth.getName());
        } else {
            log.setUsername("SYSTEM");
        }
        log.setAction(bounded(action, 80, "UNKNOWN"));
        log.setEntityType(bounded(entityType, 80, null));
        log.setEntityId(bounded(entityId, 60, null));
        log.setDetails(details);
        auditLogRepository.save(log);
    }

    public void logForUser(Long userId, String username, String role, String action, String entityType, String entityId, String details) {
        AuditLog log = new AuditLog();
        log.setUserId(userId);
        log.setUsername(bounded(username, 80, "SYSTEM"));
        log.setUserRole(bounded(role, 40, null));
        log.setAction(bounded(action, 80, "UNKNOWN"));
        log.setEntityType(bounded(entityType, 80, null));
        log.setEntityId(bounded(entityId, 60, null));
        log.setDetails(details);
        auditLogRepository.save(log);
    }

    private String bounded(String value, int maxLength, String fallback) {
        if (value == null || value.isBlank()) return fallback;
        String normalized = value.trim();
        return normalized.length() <= maxLength ? normalized : normalized.substring(0, maxLength);
    }
}

