package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.security.JwtRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserMapper {

  private final JwtRegistry jwtRegistry;

  public UserDto toDto(User user) {
    boolean online = jwtRegistry.hasActiveJwtInformationByUserId(user.getId());
    return UserDto.toDto(user, online);
  }
}
