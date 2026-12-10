package com.maneba.auth.dto;

public record ResetPasswordDto(
        String email, String password
) {
}
