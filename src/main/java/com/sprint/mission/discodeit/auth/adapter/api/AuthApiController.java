package com.sprint.mission.discodeit.auth.adapter.api;

import com.sprint.mission.discodeit.auth.adapter.api.request.UserRoleUpdateRequest;
import com.sprint.mission.discodeit.auth.adapter.api.response.JwtDto;
import com.sprint.mission.discodeit.auth.adapter.security.jwt.JwtCookieWriter;
import com.sprint.mission.discodeit.auth.adapter.security.jwt.JwtTokenProvider;
import com.sprint.mission.discodeit.auth.adapter.security.jwt.JwtTokenProvider.TokenUse;
import com.sprint.mission.discodeit.auth.application.dto.JwtInformation;
import com.sprint.mission.discodeit.auth.application.dto.LoginRequest;
import com.sprint.mission.discodeit.auth.application.provided.AuthLogin;
import com.sprint.mission.discodeit.auth.application.provided.JwtRegistry;
import com.sprint.mission.discodeit.common.exception.DiscodeitRuntimeException;
import com.sprint.mission.discodeit.common.exception.ErrorCode;
import com.sprint.mission.discodeit.user.application.dto.UserDto;
import com.sprint.mission.discodeit.user.application.provided.command.UserRoleModifier;
import com.sprint.mission.discodeit.user.application.provided.query.UserFinder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuthApiController {

  private final AuthLogin authLogin;
  private final UserFinder userFinder;
  private final UserRoleModifier roleModifier;
  private final JwtTokenProvider tokenProvider;
  private final JwtCookieWriter cookieWriter;
  private final JwtRegistry jwtRegistry;

  @RequestMapping(method = RequestMethod.POST, value = "/api/auth/login")
  public ResponseEntity<UserDto> login(@RequestBody LoginRequest request) {
    UserDto response = authLogin.login(request);
    return ResponseEntity.ok(response);
  }

//  @GetMapping("/api/auth/me")
//  public ResponseEntity<UserDto> me(
//      @AuthenticationPrincipal CustomUserDetails principal
//  ) {
//    if (principal == null) {
//      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
//    }
//    UserDto userDto = userFinder.getById(principal.getUserId());
//    return ResponseEntity.ok(userDto);
//  }

  @PutMapping("/api/auth/role")
  public ResponseEntity<UserDto> updateRole(
      @RequestBody @Valid UserRoleUpdateRequest request
  ) {
    UserDto userDto = roleModifier.updateRole(request.userId(), request.role());
    return ResponseEntity.ok(userDto);
  }

  @GetMapping("/api/auth/csrf-token")
  public ResponseEntity<Void> csrfToken() {
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/api/auth/refresh")
  public ResponseEntity<JwtDto> refresh(
      @CookieValue(name = "REFRESH_TOKEN", required = false) String refreshToken,
      HttpServletRequest request,
      HttpServletResponse response
  ) {
    if (refreshToken == null || refreshToken.isBlank()) {
      throw new DiscodeitRuntimeException(ErrorCode.INVALID_JWT);
    }
    UUID userId = tokenProvider.verify(refreshToken, TokenUse.REFRESH);
    UserDto userDto = userFinder.getById(userId);

    String newAccessToken = tokenProvider.issue(userId, TokenUse.ACCESS);
    String newRefreshToken = tokenProvider.issue(userId, TokenUse.REFRESH);
    JwtInformation replacement = new JwtInformation(userDto, newAccessToken, newRefreshToken);

    if (!jwtRegistry.rotateJwtInformation(refreshToken, replacement)) {
      throw new DiscodeitRuntimeException(ErrorCode.INVALID_JWT);
    }

    cookieWriter.writeRefreshToken(request, response, newRefreshToken);

    return ResponseEntity.ok(new JwtDto(userDto, newAccessToken));

  }

}
