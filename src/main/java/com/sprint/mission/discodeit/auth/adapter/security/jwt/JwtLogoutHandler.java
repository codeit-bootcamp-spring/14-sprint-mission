package com.sprint.mission.discodeit.auth.adapter.security.jwt;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtLogoutHandler implements LogoutHandler {

  private final JwtCookieWriter cookieWriter;

  @Override
  public void logout(HttpServletRequest request, HttpServletResponse response,
      @Nullable Authentication authentication) {
    cookieWriter.clearRefreshToken(request, response);
  }
}
