package com.sprint.mission.discodeit.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

@Component
@RequiredArgsConstructor
public class JwtLogoutHandler implements LogoutHandler {

    private final JwtTokenProvider jwtTokenProvider;
    private final JwtRegistry jwtRegistry;

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response,
        Authentication authentication) {
        Cookie cookie = WebUtils.getCookie(request, JwtTokenProvider.REFRESH_TOKEN_COOKIE_NAME);
        if (cookie != null
            && jwtRegistry.hasActiveJwtInformationByRefreshToken(cookie.getValue())) {
            jwtRegistry.invalidateJwtInformationByUserId(
                jwtTokenProvider.getUserId(cookie.getValue()));
        }
        response.addHeader(HttpHeaders.SET_COOKIE,
            jwtTokenProvider.createExpiredRefreshTokenCookie().toString());
    }
}
