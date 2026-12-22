package com.sprint.mission.discodeit.auth.application;

import com.sprint.mission.discodeit.auth.application.dto.LoginRequest;
import com.sprint.mission.discodeit.auth.application.provided.AuthLogin;
import com.sprint.mission.discodeit.auth.application.provided.JwtRegistry;
import com.sprint.mission.discodeit.common.exception.DiscodeitRuntimeException;
import com.sprint.mission.discodeit.common.exception.ErrorCode;
import com.sprint.mission.discodeit.user.application.dto.UserDto;
import com.sprint.mission.discodeit.user.application.mapper.UserMapper;
import com.sprint.mission.discodeit.user.application.provided.query.UserEntityFinder;
import com.sprint.mission.discodeit.user.application.required.PasswordHasher;
import com.sprint.mission.discodeit.user.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class AuthService implements AuthLogin {

  private final UserEntityFinder userEntityFinder;
  private final PasswordHasher passwordHasher;
  private final UserMapper userMapper;
  private final JwtRegistry jwtRegistry;

  public UserDto login(LoginRequest userRequest) {
    String name = userRequest.username();

    User user = userEntityFinder.getEntityByUsername(name);
    boolean matches = passwordHasher.matches(userRequest.password(), user.getPassword().password());

    if (!matches) {
      throw new DiscodeitRuntimeException(ErrorCode.INVALID_INFO);
    }
    boolean online = jwtRegistry.hasActiveJwtInformationByUserId(user.getId());
    return userMapper.toDto(user, online);
  }
}
