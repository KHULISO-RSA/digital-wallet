package com.maneba.auth.audit.service;

import com.maneba.auth.audit.enums.Action;
import com.maneba.auth.audit.model.AuditLog;
import com.maneba.auth.audit.repository.AuditRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditServiceImpl implements AuditService {
    //private static final org.apache.logging.log4j.Logger log = LogManager.getLogger(AuditServiceImpl.class);
    private final AuditRepository repository;

    @Override
    public void logAudit(UUID userId, String desc, Action action) {
        AuditLog l = AuditLog.builder()
                .userId(userId)
                .action(action)
                .description(desc)
                .build();

        repository.save(l);

    }
}
