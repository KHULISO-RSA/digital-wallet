package com.maneba.auth.mapper;

import com.maneba.auth.dto.AuthResponseDto;
import com.maneba.auth.dto.RequestDto;
import com.maneba.auth.dto.ResponseDto;
import com.maneba.auth.model.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {
    public User request_dto_to_user(RequestDto dto){
        User user = new User();

        user.setPassword(dto.password());
        user.setEmail(dto.name());

        return user;
    }

    public ResponseDto responseMessage(String message){
        return new ResponseDto(message);
    }

    public AuthResponseDto to_auth_response_dto(String accessToken, String refreshToken){
        return new AuthResponseDto(accessToken, refreshToken);
    }
}
