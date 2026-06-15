package com.myapp.bookstore.service;

import com.myapp.bookstore.model.AuditLog;
import com.myapp.bookstore.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void log(String username, String action, String details) {
        AuditLog auditLog = new AuditLog(username, action, details, LocalDateTime.now());
        auditLogRepository.save(auditLog);
    }
}