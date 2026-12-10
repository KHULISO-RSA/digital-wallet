package com.maneba.auth.repository;

import com.maneba.auth.model.TokenVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TokenRepository extends JpaRepository<TokenVerification, UUID> {
    TokenVerification findTokenVerificationsByToken(String token);
    List<TokenVerification> findTokenVerificationsByUser_Email(String userEmail);
}
