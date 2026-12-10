package com.maneba.auth.dto;

public record AuthResponseDto(
        String accessToken,
        String refreshToken
) {
}
