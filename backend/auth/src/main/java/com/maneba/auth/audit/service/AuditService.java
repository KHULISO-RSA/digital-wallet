package com.maneba.auth.audit.service;

import com.maneba.auth.audit.enums.Action;

import java.util.UUID;

public interface AuditService {
    void logAudit(UUID userId, String desc, Action action);
}