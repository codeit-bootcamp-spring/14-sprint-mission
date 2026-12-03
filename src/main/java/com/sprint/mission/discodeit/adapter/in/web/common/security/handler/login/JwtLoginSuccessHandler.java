package com.sprint.mission.discodeit.adapter.in.web.common.security.handler.login;

import com.sprint.mission.discodeit.adapter.in.web.common.security.jwt.JwtInformation;
import com.sprint.mission.discodeit.adapter.in.web.common.security.jwt.JwtRegistry;
import com.sprint.mission.discodeit.adapter.in.web.common.security.jwt.JwtTokenProvider;
import com.sprint.mission.discodeit.adapter.in.web.common.security.principal.CustomUserDetails;
import com.sprint.mission.discodeit.adapter.in.web.controller.auth.JwtDto;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserResult;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtLoginSuccessHandler implements AuthenticationSuccessHandler {

    private final JwtTokenProvider jwtTokenProvider;
    private final JwtRegistry registry;
    private final ObjectMapper objectMapper;

    private static final String REFRESH_TOKEN = "REFRESH_TOKEN";

    @Override
    @NullMarked
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();
        UserResult user = principal.getUser();

        String accessToken = jwtTokenProvider.generateAccessToken(user);
        JwtDto tokenResponse = JwtDto.of(user, accessToken);
        response.setStatus(HttpStatus.OK.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        String refreshToken = jwtTokenProvider.generateRefreshToken(user);
        response.addCookie(new Cookie(REFRESH_TOKEN, refreshToken));

        objectMapper.writeValue(response.getOutputStream(), tokenResponse);
        registry.registerJwtInformation(JwtInformation.of(
                user,
                accessToken,
                refreshToken
        ));
    }
}
