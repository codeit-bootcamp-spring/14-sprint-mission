package com.sprint.mission.discodeit.auth.adapter.security;

import com.sprint.mission.discodeit.auth.adapter.api.response.JwtDto;
import com.sprint.mission.discodeit.auth.adapter.security.jwt.JwtCookieWriter;
import com.sprint.mission.discodeit.auth.adapter.security.jwt.JwtTokenProvider;
import com.sprint.mission.discodeit.auth.adapter.security.jwt.JwtTokenProvider.TokenUse;
import com.sprint.mission.discodeit.auth.application.dto.JwtInformation;
import com.sprint.mission.discodeit.auth.application.provided.JwtRegistry;
import com.sprint.mission.discodeit.user.application.dto.UserDto;
import com.sprint.mission.discodeit.user.application.provided.query.UserFinder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class JwtCustomSuccessHandler implements AuthenticationSuccessHandler {

  private final UserFinder userFinder;
  private final JsonMapper jsonMapper;
  private final JwtTokenProvider jwtTokenProvider;
  private final JwtCookieWriter cookieWriter;
  private final JwtRegistry jwtRegistry;

  @Override
  public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
      Authentication authentication) throws IOException {

    CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();
    UUID userId = principal.getUserId();
    UserDto userDto = userFinder.getById(userId);

    String accessToken = jwtTokenProvider.issue(userId, TokenUse.ACCESS);
    String refreshToken = jwtTokenProvider.issue(userId, TokenUse.REFRESH);
    jwtRegistry.registerJwtInformation(new JwtInformation(userDto, accessToken, refreshToken));
    cookieWriter.writeRefreshToken(request, response, refreshToken);

    response.setStatus(HttpServletResponse.SC_OK);
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    jsonMapper.writeValue(response.getOutputStream(), new JwtDto(userDto, accessToken));
  }
}
