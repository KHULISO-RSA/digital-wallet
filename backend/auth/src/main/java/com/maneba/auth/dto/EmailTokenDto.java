package com.maneba.auth.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class EmailTokenDto {
    private String token;
    private LocalDateTime expireDate;
    private boolean isVerified;
    private boolean isVoid;

    private UUID userId;
}
