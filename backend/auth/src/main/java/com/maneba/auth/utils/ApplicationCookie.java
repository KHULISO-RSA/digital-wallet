package com.maneba.auth.utils;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class ApplicationCookie {
    private String cookieDomain;
    private boolean secure;
    private final int accessTokenExp = 3600;
    private final int refreshTokenExp = 2 * 24 * 3600;

    public void addCookies(HttpServletResponse response, String token, String refreshToken){
        ResponseCookie cookie = ResponseCookie.from("accessToken", token)
                .domain(cookieDomain)
                .path("/")
                .httpOnly(true)
                .sameSite("Lax")
                .maxAge(accessTokenExp)
                .build();


        ResponseCookie refreshCookie = ResponseCookie.from("refreshToken", refreshToken)
                .domain(cookieDomain)
                .path("/")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .maxAge(refreshTokenExp)
                .build();

        response.addHeader("Set-Cookie", cookie.toString());
        response.addHeader("Set-Cookie", refreshCookie.toString());
    }

    public void removeCookies(HttpServletResponse response){
        ResponseCookie cookie = ResponseCookie.from("accessToken", "")
                .domain(cookieDomain)
                .path("/")
                .httpOnly(true)
                .sameSite("Lax")
                .maxAge(0)
                .build();


        ResponseCookie refreshCookie = ResponseCookie.from("refreshToken", "")
                .domain(cookieDomain)
                .path("/")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .maxAge(0)
                .build();

        response.addHeader("Set-Cookie", cookie.toString());
        response.addHeader("Set-Cookie", refreshCookie.toString());
    }

}
