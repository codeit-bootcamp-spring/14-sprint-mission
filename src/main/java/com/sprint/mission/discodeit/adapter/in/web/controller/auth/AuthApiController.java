package com.sprint.mission.discodeit.adapter.in.web.controller.auth;

import com.sprint.mission.discodeit.adapter.in.web.controller.user.dto.UserDto;
import com.sprint.mission.discodeit.core.application.user.port.in.RefreshTokenUseCase;
import com.sprint.mission.discodeit.core.application.user.port.in.UserUseCase;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.JwtResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RequestMapping(value = "/api/auth")
@RestController
@RequiredArgsConstructor
public class AuthApiController {

    private static final String REFRESH_TOKEN = "REFRESH_TOKEN";

    private final UserUseCase userUseCase;
    private final RefreshTokenUseCase refreshTokenUseCase;

    @GetMapping("/csrf-token")
    public ResponseEntity<Void> getCsrfToken(CsrfToken csrfToken) {
        String tokenValue = csrfToken.getToken();
        log.debug("CSRF 토큰 요청:{}", tokenValue);

        return ResponseEntity
                .status(HttpStatus.NON_AUTHORITATIVE_INFORMATION)
                .build();
    }

    @PutMapping("/role")
    public UserDto updateUserRole(@Valid @RequestBody UserRoleUpdateRequest request) {
        return UserDto.from(userUseCase.updateUserRole(
                request.userId(),
                request.newRole()
        ));
    }

    @PostMapping("/refresh")
    public ResponseEntity<JwtDto> refresh(@CookieValue(name = REFRESH_TOKEN, required = false) @NotBlank String refreshToken) {
        JwtResult refreshed = refreshTokenUseCase.refreshToken(refreshToken);
        ResponseCookie cookie = ResponseCookie
                .from(REFRESH_TOKEN, refreshed.refreshToken())
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(JwtDto.from(refreshed));
    }
}
