package com.sprint.mission.discodeit.user.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.web.multipart.MultipartFile;

import com.sprint.mission.discodeit.common.application.BasicService;
import com.sprint.mission.discodeit.user.domain.User;
import com.sprint.mission.discodeit.user.dto.UserCreateRequestDto;
import com.sprint.mission.discodeit.user.dto.UserDto;
import com.sprint.mission.discodeit.user.dto.UserResponseDto;
import com.sprint.mission.discodeit.user.dto.UserRoleUpdateRequest;
import com.sprint.mission.discodeit.user.dto.UserUpdateRequestDto;

public interface UserService extends BasicService<UserResponseDto> {
    UserDto create(UserCreateRequestDto userRequestDto, MultipartFile profile);

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    UserDto find(UUID id);

    List<UserDto> findAll();

    UserDto updateRole(UserRoleUpdateRequest request);

    UserDto update(UUID id, UserUpdateRequestDto userUpdateRequestDto, MultipartFile profile);
}
