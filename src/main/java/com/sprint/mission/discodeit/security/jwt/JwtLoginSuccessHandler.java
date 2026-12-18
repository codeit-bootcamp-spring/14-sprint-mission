package com.sprint.mission.discodeit.security.jwt;

import com.sprint.mission.discodeit.dto.jwt.JwtDto;
import com.sprint.mission.discodeit.dto.user.UserResponseDto;
import com.sprint.mission.discodeit.security.DiscodeitUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtLoginSuccessHandler implements AuthenticationSuccessHandler {

    private final JwtTokenProvider jwtTokenProvider;
    private final ObjectMapper objectMapper;
    private final JwtRegistry jwtRegistry;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
        Authentication authentication) throws IOException {

        //로그인한 유저 정보 꺼내기
        DiscodeitUserDetails principal = (DiscodeitUserDetails) authentication.getPrincipal();
        UserResponseDto user = principal.getUserDto();

        //토큰 발급
        String accessToken = jwtTokenProvider.generateAccessToken(user.id(), user.username(), user.role());
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.id());
        jwtRegistry.registerJwtInformation(new JwtInformation(user.id(), accessToken, refreshToken));


        //Refresh Token → 쿠키
        ResponseCookie cookie = jwtTokenProvider.createRefreshTokenCookie(refreshToken);
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        // Access Token → Body (200 JwtDto)
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());


        UserResponseDto loggedInUser = user.withOnline(true);
        objectMapper.writeValue(response.getWriter(), new JwtDto(loggedInUser, accessToken));

        log.info("[LOGIN] userId={}", user.id());
    }
}
