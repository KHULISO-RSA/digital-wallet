package com.maneba.auth.audit.model;

import com.maneba.auth.audit.enums.Action;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private  UUID id;
    private UUID userId;

    @Enumerated(EnumType.STRING)
    private Action action;
    private String description;

    @CreationTimestamp
    private Instant timestamp;
}
