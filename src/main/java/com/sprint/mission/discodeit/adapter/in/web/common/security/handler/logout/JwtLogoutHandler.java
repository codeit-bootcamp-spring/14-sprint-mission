package com.sprint.mission.discodeit.adapter.in.web.common.security.handler.logout;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

@Component

public class JwtLogoutHandler implements LogoutHandler {


    @Override
    public void logout(HttpServletRequest request,
                       HttpServletResponse response,
                       @Nullable Authentication authentication) {
        Cookie refreshToken = new Cookie("REFRESH_TOKEN", "");
        refreshToken.setMaxAge(0);
        response.addCookie(refreshToken);
    }
}
