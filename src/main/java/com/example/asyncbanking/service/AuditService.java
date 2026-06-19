package com.example.asyncbanking.service;

import com.example.asyncbanking.audit.AuditLog;
import com.example.asyncbanking.repository.AuditLogRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(UUID jobId, String action, String actor, String details) {
        auditLogRepository.save(new AuditLog(jobId, action, actor, details));
    }
}
