package com.sprint.mission.discodeit.adapter.in.web.common.security.jwt;

import com.sprint.mission.discodeit.adapter.in.web.common.security.principal.CustomUserDetails;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserResult;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationEntryPoint authenticationEntryPoint;
    private final JwtRegistry jwtRegistry;

    private static final String BEARER_PREFIX = "Bearer ";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        String token = resolveBearerToken(authorization);

        if (token != null) {
            try {
                authenticate(token);
            } catch (InvalidJwtException exception) {
                SecurityContextHolder.clearContext();
                authenticationEntryPoint.commence(request, response, exception);
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private String resolveBearerToken(String header) {
        if (!StringUtils.hasText(header)
                || !header.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            return null;
        }

        return header.substring(BEARER_PREFIX.length()).strip();
    }

    private void authenticate(String token) {
        UserResult user = jwtTokenProvider.validate(token);
        if (!jwtRegistry.hasActiveJwtInformationByAccessToken(token)) {
            throw new InvalidJwtException("활성 상태가 아닌 액세스 토큰");
        }

        CustomUserDetails principal = new CustomUserDetails(user, null);
        UsernamePasswordAuthenticationToken authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal,
                null,
                principal.getAuthorities()
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
