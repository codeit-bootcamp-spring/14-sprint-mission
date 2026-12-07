package com.sprint.mission.discodeit.auth.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sprint.mission.discodeit.auth.dto.JwtDto;
import com.sprint.mission.discodeit.auth.security.DiscodeitUserDetails;
import com.sprint.mission.discodeit.auth.security.jwt.JwtInformation;
import com.sprint.mission.discodeit.auth.security.jwt.JwtRegistry;
import com.sprint.mission.discodeit.auth.security.jwt.JwtTokenProvider;
import com.sprint.mission.discodeit.common.exception.InvalidTokenException;
import com.sprint.mission.discodeit.user.application.UserService;
import com.sprint.mission.discodeit.user.dto.UserDto;
import com.sprint.mission.discodeit.user.dto.UserRoleUpdateRequest;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/auth")
public class AuthController {

    private final UserService userService;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserDetailsService userDetailsService;
    private final JwtRegistry jwtRegistry;

    @GetMapping("/csrf-token")
    public ResponseEntity<Void> getCsrfToken(CsrfToken csrfToken) {
        String tokenValue = csrfToken.getToken();
        log.debug("CSRF 토큰 요청: {}", tokenValue);
        return ResponseEntity
            .status(HttpStatus.NON_AUTHORITATIVE_INFORMATION)
            .build();
    }

    @PutMapping("/role")
    public ResponseEntity<UserDto> updateRole(@RequestBody UserRoleUpdateRequest request) {
        return ResponseEntity.ok(userService.updateRole(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<JwtDto> refresh(
        @CookieValue(value = "REFRESH_TOKEN", required = false) String refreshToken,
        HttpServletResponse response) {

        if (refreshToken == null
            || !jwtTokenProvider.validateRefreshToken(refreshToken)
            || !jwtRegistry.hasActiveJwtInformationByRefreshToken(refreshToken)) {
            throw new InvalidTokenException();
        }

        DiscodeitUserDetails userDetails;
        try {
            userDetails = (DiscodeitUserDetails)userDetailsService
                .loadUserByUsername(jwtTokenProvider.getUsername(refreshToken));
        } catch (UsernameNotFoundException e) {
            throw new InvalidTokenException();
        }

        String newAccessToken = jwtTokenProvider.generateAccessToken(userDetails);
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(userDetails);

        jwtRegistry.rotateJwtInformation(refreshToken,
            new JwtInformation(userDetails.getUserDto(), newAccessToken, newRefreshToken));

        Cookie cookie = new Cookie("REFRESH_TOKEN", newRefreshToken);
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(60 * 60 * 24 * 7);
        response.addCookie(cookie);

        return ResponseEntity.ok(new JwtDto(userDetails.getUserDto(), newAccessToken));
    }
}
