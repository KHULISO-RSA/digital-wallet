package com.maneba.auth.security;

import com.maneba.auth.enums.ErrorCode;
import com.maneba.auth.exception.BusinessException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import io.jsonwebtoken.security.Keys;
//import io.jsonwebtoken.*;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtService {
    @Value("${security.jwt.secret-key}")
    private String jwtSecret;
    @Value("${security.jwt.expiration-time}")
    private long expirationTime;
    @Value("${security.jwt.refresh-expiration}")
    private long refreshExpiration;

    private SecretKey secretKey;

    @PostConstruct
    public void initialize(){
        this.secretKey = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(String username, String role, UUID userId){
        return Jwts.builder().subject(username)
                .claim("role", role)
                .claim("userId", userId.toString())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationTime))
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    public String generateRefreshToken(String username){
        return Jwts.builder()
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + refreshExpiration))
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    public Claims extractAllClaims(String token){
        try {
            return Jwts.parser().verifyWith(secretKey)
                    .build().parseSignedClaims(token).getPayload();
        }catch (Exception e){
            throw new RuntimeException("Error " + e.getMessage());
        }
    }

    public String extractUsername(String token){
        try {
            return extractAllClaims(token).getSubject();
        }catch (Exception e){
            throw new BusinessException(ErrorCode.TOKEN_INVALID);
        }
    }

    public String extractRole(String token){
        try {
            return extractAllClaims(token).get("role", String.class);
        } catch (RuntimeException e) {
            throw new RuntimeException(e);
        }
    }

    public UUID extractUserId(String token){
        try{
            String userId = extractAllClaims(token).get("userId", String.class);
            return UUID.fromString(userId);
        }catch (Exception e){
            throw new RuntimeException(e);
        }
    }

    public boolean isTokenExpired(String token){
        try{
            return extractAllClaims(token).getExpiration().before(new Date());
        } catch (RuntimeException e) {
            return true;
            //throw new RuntimeException(e);
        }
    }

    public boolean isTokenValid(String token, String username){
        try{
            final String extractedUsername = extractUsername(token);
            return (extractedUsername.equals(username) && !isTokenExpired(token));
        } catch (RuntimeException e) {
            return false;
        }
    }

    //refresh access token

}
