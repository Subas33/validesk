package com.validesk.attendance.service;

import com.validesk.attendance.model.AppUser;
import com.validesk.attendance.model.AuditLog;
import com.validesk.attendance.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final AuditLogRepository auditLogs;

    public AuditService(AuditLogRepository auditLogs) {
        this.auditLogs = auditLogs;
    }

    public void record(AppUser actor, String action, String entityType, Object entityId, String details) {
        AuditLog log = new AuditLog();
        log.setActor(actor);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId == null ? null : String.valueOf(entityId));
        log.setDetails(details);
        auditLogs.save(log);
    }
}
