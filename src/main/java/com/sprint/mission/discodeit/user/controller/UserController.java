package com.sprint.mission.discodeit.user.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.sprint.mission.discodeit.user.application.UserService;
import com.sprint.mission.discodeit.user.dto.UserCreateRequestDto;
import com.sprint.mission.discodeit.user.dto.UserDto;
import com.sprint.mission.discodeit.user.dto.UserUpdateRequestDto;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/users")
public class UserController {

    private final UserService userService;

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserDto create(@Valid @RequestPart(value = "userCreateRequest") UserCreateRequestDto request,
        @RequestPart(value = "profile", required = false) MultipartFile profile) {
        log.debug("사용자 생성 요청 - username : {}, hasProfile : {}", request.username(), profile != null);
        return userService.create(request, profile);
    }

    @PatchMapping(value = "/{userId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserDto update(@PathVariable UUID userId,
        @Valid @RequestPart("userUpdateRequest") UserUpdateRequestDto request,
        @RequestPart(value = "profile", required = false) MultipartFile profile) {
        log.debug("사용자 수정 요청 - userId : {}, hasProfile : {}", userId, profile != null);
        return userService.update(userId, request, profile);
    }

    @DeleteMapping(value = "/{userId}")
    public void delete(@PathVariable UUID userId) {
        log.debug("사용자 삭제 요청 - userId : {}", userId);
        userService.delete(userId);
    }

    @GetMapping
    public List<UserDto> findAll() {
        log.debug("사용자 목록 조회 요청");
        return userService.findAll();
    }

}
