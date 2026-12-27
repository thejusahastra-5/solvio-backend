package com.solvio.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solvio.entity.AdminAuditLog;
import com.solvio.repository.AdminAuditLogRepository;

@Service
public class AdminAuditService {

    private final AdminAuditLogRepository auditLogRepository;

    public AdminAuditLogRepository getAuditLogRepository() {
        return auditLogRepository;
    }

    public AdminAuditService(AdminAuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void record(
            String adminEmail,
            String actionType,
            String targetType,
            Long targetId,
            String summary) {

        AdminAuditLog log = new AdminAuditLog();
        log.setAdminEmail(adminEmail == null || adminEmail.isBlank() ? "SYSTEM_ADMIN" : adminEmail);
        log.setActionType(actionType);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setSummary(summary);
        auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<AdminAuditLog> getRecentLogs() {
        return auditLogRepository.findTop50ByOrderByCreatedAtDesc();
    }
}
