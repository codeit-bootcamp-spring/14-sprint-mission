package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.AuthApi;
import com.sprint.mission.discodeit.dto.data.JwtDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.RoleUpdateRequest;
import com.sprint.mission.discodeit.security.jwt.JwtInformation;
import com.sprint.mission.discodeit.security.jwt.JwtTokenProvider;
import com.sprint.mission.discodeit.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/auth")
public class AuthController implements AuthApi {

  private final AuthService authService;
  private final JwtTokenProvider jwtTokenProvider;

  @GetMapping("csrf-token")
  public ResponseEntity<Void> getCsrfToken(CsrfToken csrfToken) {
    log.debug("CSRF 토큰 요청");
    log.trace("CSRF 토큰: {}", csrfToken.getToken());
    return ResponseEntity
            .status(HttpStatus.NO_CONTENT)
            .build();
  }

  // 리프레시 토큰(쿠키)으로 엑세스 토큰 재발급 (새로고침 시 프론트엔드가 호출)
  @PostMapping("refresh")
  public ResponseEntity<JwtDto> refresh(
          @CookieValue(value = JwtTokenProvider.REFRESH_TOKEN_COOKIE_NAME, required = false)
          String refreshToken,
          HttpServletResponse response
  ) {
    log.info("토큰 재발급 요청");
    JwtInformation jwtInformation = authService.refreshToken(refreshToken);

    // Rotation 으로 새로 발급된 리프레시 토큰을 쿠키에 다시 저장
    response.addCookie(
            jwtTokenProvider.generateRefreshTokenCookie(jwtInformation.getRefreshToken()));

    return ResponseEntity
            .status(HttpStatus.OK)
            .body(new JwtDto(jwtInformation.getUserDto(), jwtInformation.getAccessToken()));
  }

  @PutMapping("role")
  public ResponseEntity<UserDto> updateRole(@RequestBody RoleUpdateRequest request) {
    log.info("권한 수정 요청");
    UserDto userDto = authService.updateRole(request);

    return ResponseEntity
            .status(HttpStatus.OK)
            .body(userDto);
  }
}