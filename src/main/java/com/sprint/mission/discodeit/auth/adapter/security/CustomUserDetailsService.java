package com.sprint.mission.discodeit.auth.adapter.security;

import com.sprint.mission.discodeit.common.exception.DiscodeitRuntimeException;
import com.sprint.mission.discodeit.common.exception.ErrorCode;
import com.sprint.mission.discodeit.user.application.provided.query.UserEntityFinder;
import com.sprint.mission.discodeit.user.domain.User;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

  private final UserEntityFinder userEntityFinder;

  @Override
  public UserDetails loadUserByUsername(
      String username) {
    try {
      User user = userEntityFinder.getEntityByUsername(username);
      return toPrincipal(user, user.getPassword().password());

    } catch (DiscodeitRuntimeException e) {
      if (e.getErrorCode() == ErrorCode.USER_NOT_FOUND) {
        throw new UsernameNotFoundException("사용자 정보를 다시 확인해주세요.", e);
      }
      throw e;
    }
  }

  public CustomUserDetails loadUserById(UUID userId) {
    User user = userEntityFinder.getEntityById(userId);
    return toPrincipal(user, null);
  }


  private CustomUserDetails toPrincipal(User user, String password) {
    return CustomUserDetails.builder()
        .userId(user.getId())
        .username(user.getUsername())
        .password(password)
        .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())))
        .build();
  }
}