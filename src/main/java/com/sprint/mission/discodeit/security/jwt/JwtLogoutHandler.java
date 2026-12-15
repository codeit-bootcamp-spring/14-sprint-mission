package com.sprint.mission.discodeit.security.jwt;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

/**
 * 로그아웃 시 리프레시 토큰 쿠키를 삭제하고, 레지스트리에서 토큰을 무효화합니다.
 * 로그아웃 API 는 permitAll 이라 authentication 이 null 일 수 있으므로 쿠키를 기준으로 처리합니다.
 */
@Component
@RequiredArgsConstructor
public class JwtLogoutHandler implements LogoutHandler {

    private final JwtTokenProvider jwtTokenProvider;
    private final JwtRegistry jwtRegistry;

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response,
                       Authentication authentication) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            Arrays.stream(cookies)
                    .filter(cookie -> cookie.getName().equals(JwtTokenProvider.REFRESH_TOKEN_COOKIE_NAME))
                    .findFirst()
                    .ifPresent(cookie -> {
                        String refreshToken = cookie.getValue();
                        if (jwtTokenProvider.validateRefreshToken(refreshToken)) {
                            jwtRegistry.invalidateJwtInformationByUserId(
                                    jwtTokenProvider.getUserIdFromToken(refreshToken));
                        }
                    });
        }

        // 브라우저의 리프레시 토큰 쿠키 삭제
        response.addCookie(jwtTokenProvider.generateRefreshTokenExpirationCookie());
    }
}