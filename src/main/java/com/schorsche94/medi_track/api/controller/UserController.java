package com.schorsche94.medi_track.api.controller;

import com.schorsche94.medi_track.api.dto.UserRequestDto;
import com.schorsche94.medi_track.api.dto.UserResponseDto;
import com.schorsche94.medi_track.api.mapper.UserApiMapper;
import com.schorsche94.medi_track.domain.model.User;
import com.schorsche94.medi_track.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/v1/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;
    private final UserApiMapper userMapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponseDto create(@RequestBody UserRequestDto request) {
        if (request == null || request.chatId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "chatId is required");
        }
        var user = User.builder()
                .chatId(request.chatId()).firstName(request.firstName()).lastName(request.lastName()).username(request.username()).build();
        return userMapper.toResponseDto(userService.createUser(user));
    }
}
