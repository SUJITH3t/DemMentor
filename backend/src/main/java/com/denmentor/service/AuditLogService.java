package com.denmentor.service;

import com.denmentor.entity.AuditLog;
import com.denmentor.repository.AuditLogRepository;
import com.denmentor.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public void log(UUID organizationId, UUID branchId, String action, String resourceType, String resourceId, String details) {
        AuditLog entry = new AuditLog();
        entry.setOrganizationId(organizationId);
        entry.setBranchId(branchId);
        entry.setAction(action);
        entry.setResourceType(resourceType);
        entry.setResourceId(resourceId);
        entry.setDetails(details);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            entry.setActorUserId(user.getUserId());
            entry.setActorEmail(user.getEmail());
            entry.setActorRole(user.getRoleCode());
        }

        auditLogRepository.save(entry);
    }
}

