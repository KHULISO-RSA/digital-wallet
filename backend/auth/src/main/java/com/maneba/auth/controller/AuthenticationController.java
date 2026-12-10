package com.maneba.auth.controller;

import com.maneba.auth.audit.model.AuditLog;
import com.maneba.auth.dto.*;
import com.maneba.auth.model.TokenVerification;
import com.maneba.auth.model.User;
import com.maneba.auth.service.AuthenticationService;
import com.maneba.auth.utils.ApplicationCookie;
import jakarta.servlet.http.HttpServletResponse;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@AllArgsConstructor
@RequestMapping("api/auth")
public class AuthenticationController {
    private final AuthenticationService service;
    private final ApplicationCookie cookie;

    @PostMapping("/sign")
    public ResponseEntity<ResponseDto> signUp(@RequestBody RequestDto dto){
        return ResponseEntity.ok(service.signIn(dto));
    }

    @PostMapping("/log")
    public ResponseEntity<AuthResponseDto> logIn(@RequestBody RequestDto dto, HttpServletResponse response){
        AuthResponseDto responseDto = service.login(dto);
        cookie.addCookies(response, responseDto.accessToken(), responseDto.refreshToken());
        return ResponseEntity.ok(responseDto);
    }

    @PostMapping("/token")
    public ResponseEntity<ResponseDto> requestToken(@RequestBody RequestEmailToken request){
        return ResponseEntity.ok(service.requestToken(request.email()));
    }

    @GetMapping("/verify/{token}")
    public ResponseEntity<ResponseDto> verify(@PathVariable String token){
        return ResponseEntity.ok(service.verifyEmail(token));
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@CookieValue("refreshToken") String refresh,HttpServletResponse response){
        AuthResponseDto auth = service.refreshUserToken(refresh);
        //add to cookie
        cookie.addCookies(response, auth.accessToken(), auth.refreshToken());

        return ResponseEntity.ok(auth);
    }

    //Logout
    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletResponse response, @CookieValue("accessToken") String token){
        service.logout(token);
        cookie.removeCookies(response);

        return ResponseEntity.ok(Map.of("message","User logged out"));
    }

    //PASSWORD REST
    //initiate reset
    @PostMapping("/initiate")
    public ResponseEntity<?> initiatePasswordRequest(@RequestBody RequestEmailToken dto){
        service.requestPasswordReset(dto.email());

        return ResponseEntity.ok(Map.of("message", "Reset password email is sent"));
    }

    //reset password
    @PostMapping("/reset")
    public ResponseEntity<?> resetPassword(@RequestBody ResetPasswordDto dto){
        service.resetPassword(dto.email(), dto.password());

        return ResponseEntity.ok(Map.of("message", "Password reset successful"));
    }

    @GetMapping("/get")
    public List<User> getUsers(){
        return service.getAll();
    }

    @GetMapping("/get-token")
    public List<TokenVerification> getToken(){
        return service.getTokens();
    }

    @GetMapping("/get-audit")
    public List<AuditLog> getAudit(){
        return service.getLog();
    }
}
