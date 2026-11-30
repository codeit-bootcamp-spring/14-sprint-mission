package com.sprint.mission.discodeit.auth.adapter.security.jwt;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.stereotype.Component;

@Component
public class JwtCookieWriter {

  public void writeRefreshToken(
      HttpServletRequest request,
      HttpServletResponse response,
      String refreshToken
  ) {
    writeCookie(request, response, refreshToken, 7);
  }


  public void clearRefreshToken(HttpServletRequest request, HttpServletResponse response) {
    writeCookie(request, response, "", 0);
  }

  private static void writeCookie(HttpServletRequest request, HttpServletResponse response,
      String refreshToken, int maxAge) {
    Cookie cookie = new Cookie("REFRESH_TOKEN", refreshToken);
    cookie.setHttpOnly(true);
    cookie.setSecure(request.isSecure());
    cookie.setPath("/api/auth");
    cookie.setAttribute("SameSite", "Lax");
    cookie.setMaxAge(Math.toIntExact(Duration.ofDays(maxAge).toSeconds()));

    response.addCookie(cookie);
  }
}
