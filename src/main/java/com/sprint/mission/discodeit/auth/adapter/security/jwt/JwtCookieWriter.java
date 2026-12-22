package com.sprint.mission.discodeit.auth.adapter.security.jwt;

import com.sprint.mission.discodeit.common.config.JwtProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtCookieWriter {

  private final JwtProperties jwtProperties;

  public void writeRefreshToken(
      HttpServletResponse response,
      String refreshToken
  ) {
    writeCookie(response, refreshToken, jwtProperties.refreshTokenTtl());
  }


  public void clearRefreshToken(HttpServletResponse response) {
    writeCookie(response, "", Duration.ZERO);
  }

  private void writeCookie(HttpServletResponse response,
      String refreshToken, Duration maxAge) {
    Cookie cookie = new Cookie("REFRESH_TOKEN", refreshToken);
    cookie.setHttpOnly(true);
    cookie.setSecure(jwtProperties.cookieSecure());
    cookie.setPath("/api/auth");
    cookie.setAttribute("SameSite", "Lax");
    cookie.setMaxAge(Math.toIntExact(maxAge.toSeconds()));

    response.addCookie(cookie);
  }
}
