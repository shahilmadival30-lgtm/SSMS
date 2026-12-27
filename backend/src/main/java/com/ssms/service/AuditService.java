package com.ssms.service;

import com.ssms.entity.AuditLog;
import com.ssms.repository.AuditLogRepository;
import com.ssms.security.CustomUserDetails;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void log(Long institutionId, String action, String entityType, String entityId, String details) {
        AuditLog entry = new AuditLog();
        entry.setInstitutionId(institutionId);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details);
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails u) {
            entry.setActorUserId(u.getId());
            entry.setActorUsername(u.getUsername());
            if (entry.getInstitutionId() == null) {
                entry.setInstitutionId(u.getInstitutionId());
            }
        }
        auditLogRepository.save(entry);
    }

    public void logWithActor(Long institutionId, Long actorUserId, String actorUsername,
                             String action, String entityType, String entityId, String details) {
        AuditLog entry = new AuditLog();
        entry.setInstitutionId(institutionId);
        entry.setActorUserId(actorUserId);
        entry.setActorUsername(actorUsername);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details);
        auditLogRepository.save(entry);
    }
}
