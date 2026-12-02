package com.sprint.mission.discodeit.auth.adapter.security.jwt;

import com.sprint.mission.discodeit.auth.application.provided.JwtRegistry;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

@Component
@RequiredArgsConstructor
public class JwtLogoutHandler implements LogoutHandler {

  private final JwtCookieWriter cookieWriter;
  private final JwtRegistry jwtRegistry;

  @Override
  public void logout(HttpServletRequest request, HttpServletResponse response,
      @Nullable Authentication authentication) {
    Cookie cookie = WebUtils.getCookie(request, "REFRESH_TOKEN");
    if (cookie != null) {
      jwtRegistry.invalidateJwtInformationByRefreshToken(cookie.getValue());
    }

    cookieWriter.clearRefreshToken(request, response);
  }
}
