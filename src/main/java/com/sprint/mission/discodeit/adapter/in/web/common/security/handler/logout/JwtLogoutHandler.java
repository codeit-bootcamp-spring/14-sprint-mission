package com.sprint.mission.discodeit.adapter.in.web.common.security.handler.logout;

import com.sprint.mission.discodeit.adapter.in.web.common.security.jwt.JwtRegistry;
import com.sprint.mission.discodeit.adapter.in.web.common.security.jwt.JwtTokenProvider;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class JwtLogoutHandler implements LogoutHandler {

    private final JwtRegistry jwtRegistry;
    private final JwtTokenProvider jwtTokenProvider;

    @Override
    public void logout(HttpServletRequest request,
                       HttpServletResponse response,
                       @Nullable Authentication authentication) {
        Arrays.stream(request.getCookies())
                .filter(cookie -> "REFRESH_TOKEN".equals(cookie.getName()))
                .findFirst()
                .ifPresent(cookie -> {
                    String token = cookie.getValue();
                    UUID userId = jwtTokenProvider.validate(token).id();
                    jwtRegistry.invalidateJwtInformationByUserId(userId);

                    cookie.setValue("");
                    cookie.setMaxAge(0);
                    response.addCookie(cookie);
                });
    }
}
