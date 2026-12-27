package com.sprint.mission.discodeit.user.application;

import com.sprint.mission.discodeit.auth.application.provided.JwtRegistry;
import com.sprint.mission.discodeit.user.application.dto.UserDto;
import com.sprint.mission.discodeit.user.application.mapper.UserMapper;
import com.sprint.mission.discodeit.user.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserDtoAssembler {

  private final UserMapper userMapper;
  private final JwtRegistry jwtRegistry;

  public UserDto toDto(User user) {
    if (user == null) {
      return null;
    }
    boolean online = jwtRegistry.hasActiveJwtInformationByUserId(user.getId());

    return userMapper.toDto(user, online);

  }
}
