package com.maneba.auth.enums;

import lombok.Getter;
import org.springframework.http.HttpStatus;
@Getter
public enum ErrorCode {
    USER_NOT_FOUND("USER_NOT_FOUND", "User not found for %s ", HttpStatus.NOT_FOUND),
    EMAIL_EXISTS("EMAIL_EXISTS", "Email already exists", HttpStatus.CONFLICT),
    EMAIL_VERIFIED("EMAIL_VERIFIED", "Email is already verified", HttpStatus.FOUND),
    USER_NOT_VERIFIED("USER_NOT_VERIFIED", "User is not verified", HttpStatus.BAD_REQUEST),
    EMAIL_TOKEN_EXPIRED("EMAIL_TOKEN_EXPIRED", "Current token is not valid", HttpStatus.BAD_REQUEST),
    USER_VERIFIED("USER_VERIFIED", "User is already verified", HttpStatus.CONFLICT),
    USER_NOT_ACTIVE("USER_NOT_ACTIVE", "User is not active", HttpStatus.BAD_REQUEST),
    USER_ALREADY_LOGGED_IN("USER_ALREADY_LOGGED_IN", "User is already logged in", HttpStatus.CONFLICT),
    TOKEN_INVALID("TOKEN_INVALID", "Token invalid", HttpStatus.CONFLICT),
    PASSWORD_MAIL_WRONG("PASSWORD_MAIL_WRONG", "Bad password or email", HttpStatus.BAD_REQUEST),
    ;
    private final String code;
    private final String defaultMessage;
    private final HttpStatus status;


    ErrorCode(String code, String defaultMessage, HttpStatus status) {
        this.code = code;
        this.defaultMessage = defaultMessage;
        this.status = status;
    }
}
