package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.AuthApi;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.UserRoleUpdateRequest;
import com.sprint.mission.discodeit.security.DiscodeitUserDetails;
import com.sprint.mission.discodeit.service.AuthService;
import com.sprint.mission.discodeit.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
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
  private final UserService userService;

  @GetMapping("csrf-token")
  @Override
  public ResponseEntity<Void> getCsrfToken(CsrfToken csrfToken) {
    //GET 요청에서는 토큰이 자동으로 만들어지지 않으므로, 직접 꺼내서 생성되게 함
    String tokenValue = csrfToken.getToken();
    log.debug("CSRF 토큰 요청: {}", tokenValue);
    return ResponseEntity
            .status(HttpStatus.NON_AUTHORITATIVE_INFORMATION)
            .build();
  }
  @GetMapping("me")
  @Override
  public ResponseEntity<UserDto> me(@AuthenticationPrincipal DiscodeitUserDetails userDetails) {
    // 로그인하지 않았으면 userDetails가 null입니다.
    if (userDetails == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
    // 세션에 담긴 정보는 로그인 시점 기준이므로, 최신 정보를 다시 조회해서 응답합니다.
    UserDto userDto = userService.find(userDetails.getUserDto().id());
    return ResponseEntity
            .status(HttpStatus.OK)
            .body(userDto);
  }

  @PutMapping("role")
  @Override
  public ResponseEntity<UserDto> updateRole(@RequestBody @Valid UserRoleUpdateRequest request) {
    log.info("사용자 권한 수정 요청: userId={}, newRole={}", request.userId(), request.newRole());
    UserDto userDto = authService.updateRole(request);
    return ResponseEntity
            .status(HttpStatus.OK)
            .body(userDto);
  }

}
