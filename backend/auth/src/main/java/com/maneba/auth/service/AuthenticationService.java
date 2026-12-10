package com.maneba.auth.service;

import com.maneba.auth.audit.enums.Action;
import com.maneba.auth.audit.model.AuditLog;
import com.maneba.auth.audit.repository.AuditRepository;
import com.maneba.auth.audit.service.AuditServiceImpl;
import com.maneba.auth.dto.*;
import com.maneba.auth.enums.ErrorCode;
import com.maneba.auth.enums.Token;
import com.maneba.auth.exception.BusinessException;
import com.maneba.auth.mapper.UserMapper;
import com.maneba.auth.model.TokenVerification;
import com.maneba.auth.model.User;
import com.maneba.auth.repository.TokenRepository;
import com.maneba.auth.repository.UserRepository;
import com.maneba.auth.role.Role;
import com.maneba.auth.security.JwtService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthenticationService {
    private final UserRepository repository;
    private final UserMapper mapper;
    private final TokenRepository tokenRepository;
    private final VerificationService verificationService;
    private final VerifyEmailService emailService;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;
    private final AuthenticationManager authManager;
    private final AuditServiceImpl auditService;
    private final AuditRepository auditRepository;

    @Transactional
    public ResponseDto signIn(RequestDto dto){

        //check if request email exits
        boolean isExisting = repository.existsUserByEmail(dto.name());

        //if user with email found throw an exception
        if(isExisting){
            throw new BusinessException(ErrorCode.EMAIL_EXISTS);
        }

        //create user
        User user = mapper.request_dto_to_user(dto);
        user.setPassword(encoder.encode(user.getPassword()));
        user.setRole(Role.HOLDER);


        //generate token and encrypt it
        String token = verificationService.generateToken();
        String encryptToken = verificationService.encryptToken(token);

        //create token object
        TokenVerification verification = new TokenVerification();
        verification.setToken(encryptToken);
        verification.setExpiryTime(LocalDateTime.now(ZoneId.of("Africa/Johannesburg")).plusMinutes(10));

        //create verify link
        String verificationLink =
                "http://localhost:8081/api/auth/verify/" + token;

        String subject = "Verification Email";

        //set token
        verification.setUser(user);
        verification.setTokenSign(Token.CREATE_LOG_IN);
        tokenRepository.save(verification);
        repository.save(user);
        auditService.logAudit(user.getId(), "Signing user", Action.USER_REGISTRATION);

        //send verification email
        emailService.verifyEmail(user.getEmail(), subject, verificationLink);
        auditService.logAudit(user.getId(), "Sending email to user", Action.SEND_EMAIL);

        return mapper.responseMessage("Email sent to " + user.getEmail() + " for verification");
    }

    @Transactional
    public AuthResponseDto login(RequestDto dto){
        //First check if user exists
        boolean isExisting = repository.existsUserByEmail(dto.name());
        if (!isExisting)
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);

        try {
            Authentication auth = authManager.authenticate(new UsernamePasswordAuthenticationToken(dto.name(), dto.password()));

            User user = (User) auth.getPrincipal();
            assert user != null;

            if(user.isActive())
                throw new BusinessException(ErrorCode.USER_ALREADY_LOGGED_IN);

            if(!user.isVerified())
                throw new BusinessException(ErrorCode.USER_NOT_VERIFIED);

            user.setActive(true);
            String token = jwtService.generateToken(user.getEmail(), user.getRole().name(), user.getId());
            String refreshToken = jwtService.generateRefreshToken(user.getEmail());
            auditService.logAudit(user.getId(), "User logging in", Action.LOGIN_SUCCESS);
            return mapper.to_auth_response_dto(token, refreshToken);
        }catch (BadCredentialsException e){
            User failedUser = repository.findUserByEmail(dto.name()).orElseThrow();
            auditService.logAudit(failedUser.getId(), "Failed user log in", Action.LOGIN_FAILED);
            throw new BusinessException(ErrorCode.PASSWORD_MAIL_WRONG);
        }
    }

    //Handles login_sing_in and password reset requests
    @Transactional
    public ResponseDto verifyEmail(String token){
        //hash it
        String hashedToken = verificationService.encryptToken(token);
        TokenVerification verification = tokenRepository.findTokenVerificationsByToken(hashedToken);

        if(verification != null){
            User user = verification.getUser();
            if(verification.isVoid()) {
                auditService.logAudit(user.getId(), "Token is invalid", Action.TOKEN_VOID);
                throw new BusinessException(ErrorCode.EMAIL_TOKEN_EXPIRED);
            }

            if(verification.isVerified()) {
                auditService.logAudit(user.getId(), "Token already verified", Action.TOKEN_VERIFIED);
                throw new BusinessException(ErrorCode.EMAIL_VERIFIED);
            }

            boolean isExpired = verification.getExpiryTime().isAfter(LocalDateTime.now(ZoneId.of("Africa/Johannesburg")));

            if(!isExpired) {
                auditService.logAudit(user.getId(), "Token is expired", Action.TOKEN_EXPIRED);
                throw new BusinessException(ErrorCode.EMAIL_VERIFIED);
            }

            if(verification.getTokenSign().name().equalsIgnoreCase(Token.CREATE_LOG_IN.name())){
                verification.getUser().setVerified(true);
            }else {
                verification.getUser().setPasswordVerified(true);
            }

            verification.setVerified(true);
            verification.setVoid(true);
            tokenRepository.save(verification);

            auditService.logAudit(verification.getUser().getId(), "Email verification", Action.EMAIL_VERIFICATION);
            return mapper.responseMessage("Email verified");

        }
        auditService.logAudit(null, "Failed email verification", Action.VERIFICATION_FAILED);

        throw new BusinessException(ErrorCode.TOKEN_INVALID);
    }

    @Transactional
    public ResponseDto requestToken(String email){
        User user = repository.findUserByEmail(email).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        //System.out.println(user.getEmailToken());
        if(user.isVerified())
            throw new BusinessException(ErrorCode.USER_VERIFIED);

        List<TokenVerification> userTokens = tokenRepository.findTokenVerificationsByUser_Email(email);

        //invalidate all previous signin_login tokens
        userTokens.forEach(token -> {
            if(token.getTokenSign().name().equalsIgnoreCase(Token.CREATE_LOG_IN.name())){
                token.setVoid(true);
            }
        });

        //generate new token
        String token = verificationService.generateToken();
        String hashedToken = verificationService.encryptToken(token);

        TokenVerification verification = new TokenVerification();
        verification.setToken(hashedToken);
        verification.setUser(user);
        verification.setTokenSign(Token.CREATE_LOG_IN);

        verification.setExpiryTime(LocalDateTime.now(ZoneId.of("Africa/Johannesburg")).plusMinutes(10));

        String verificationLink =
                "http://localhost:8081/api/auth/verify/" + token;

        String subject = "Verification Email";

        tokenRepository.saveAll(userTokens);
        tokenRepository.save(verification);
        auditService.logAudit(user.getId(), "Request sign up token", Action.SIGN_UP_TOKEN);

        //send verification email
        emailService.verifyEmail(user.getEmail(), subject, verificationLink);
        auditService.logAudit(user.getId(), "Sending email to user", Action.SEND_EMAIL);

        return mapper.responseMessage("Email sent to " + user.getEmail() + " for verification");

    }

    //refresh token
    public AuthResponseDto refreshUserToken(String refreshToken){
        //Extract user from token
        String username = jwtService.extractUsername(refreshToken);
        if(jwtService.isTokenExpired(refreshToken))
            throw new RuntimeException("Token expired");

        User user = repository.findUserByEmail(username).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        //generate the token
        String token = jwtService.generateToken(user.getUsername(), user.getRole().name(), user.getId());
        String newRefreshToken = jwtService.generateRefreshToken(user.getUsername());
        auditService.logAudit(user.getId(), "Refresh user access token", Action.TOKEN_REFRESH);
        return mapper.to_auth_response_dto(token, newRefreshToken);
    }

    //USes cookie header to get token then username then logout user
    @Transactional
    public void logout(String token){
        String username = jwtService.extractUsername(token);
        User user = repository.findUserByEmail(username).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        if (user.isActive()){
            user.setActive(false);
            repository.save(user);
            auditService.logAudit(user.getId(), "User logout", Action.USER_LOGOUT);
        }else
            throw new BusinessException(ErrorCode.USER_NOT_ACTIVE);
    }

    //reset password
    //@Transactional
    public void requestPasswordReset(String email){
        //check if user exists
        User user = repository.findUserByEmail(email).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        //see if user has valid PASSWORD TOKENS
        List<TokenVerification> userTokens = tokenRepository.findTokenVerificationsByUser_Email(email);
        userTokens.forEach(token -> {
            if(token.getTokenSign().name().equalsIgnoreCase(Token.PASSWORD.name())){
                token.setVoid(true);
            }
        });

        //user exists initialize password reset => token
        String token = verificationService.generateToken();
        String hashedToken = verificationService.encryptToken(token);

        //Token
        TokenVerification passwordToken = new TokenVerification();
        passwordToken.setTokenSign(Token.PASSWORD);
        passwordToken.setExpiryTime(LocalDateTime.now(ZoneId.of("Africa/Johannesburg")).plusMinutes(5));
        passwordToken.setToken(hashedToken);
        passwordToken.setUser(user);
        tokenRepository.saveAll(userTokens);
        tokenRepository.save(passwordToken);
        auditService.logAudit(user.getId(), "Initiate password reset", Action.PASSWORD_RESET_INIT);

        String url = "http://localhost:8081/api/auth/verify/" + token;

        //Send email
        emailService.requestPasswordMail(email, "Password Reset", url);
        auditService.logAudit(user.getId(), "Sending email to user", Action.SEND_EMAIL);
    }

    public void resetPassword(String email, String newPassword){
        //Get user
        User user = repository.findUserByEmail(email).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        //check if user has verified
        if(!user.isPasswordVerified())
            throw new BusinessException(ErrorCode.TOKEN_INVALID);

        user.setPassword(encoder.encode(newPassword));
        auditService.logAudit(user.getId(), "User reset password", Action.PASSWORD_RESET);

        repository.save(user);
    }



    public List<User> getAll(){
        /*List<User> users = repository.findAll();
        List<UserDto> userDtos = new ArrayList<>();


        for(User u : users){
            List<UUID> tokenIds = new ArrayList<>();
            UserDto dto = new UserDto();
            /*for (TokenVerification v: u.getEmailToken()){
                tokenIds.add(v.getId());
            }

            dto.setEmail(u.getEmail());
            dto.setActive(u.isActive());
            dto.setVerified(u.isVerified());
            dto.setRole(u.getRole().name());
            dto.setTokens(tokenIds);

            userDtos.add(dto);
        }*/

        return repository.findAll();

    }

    public List<TokenVerification> getTokens(){
        /*return tokenRepository.findAll().stream()
                .map(
                        t ->  EmailTokenDto.builder()
                                .token(t.getToken()).expireDate(t.getExpiryTime())
                                .isVerified(t.isVerified()).isVoid(t.isVoid())
                                .userId(t.getId()).build()
                ).toList();*/

        return tokenRepository.findAll();
    }

    private User getUserFromDB(String email){
        return repository.findUserByEmail(email).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    public List<AuditLog> getLog(){
        return auditRepository.findAll();
    }
}
