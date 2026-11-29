package com.sprint.mission.discodeit.adapter.in.web.common.security;

import com.nimbusds.jwt.SignedJWT;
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
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.text.ParseException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationEntryPoint authenticationEntryPoint;

    private static final String BEARER_PREFIX = "Bearer ";
    private final ObjectMapper objectMapper;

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
        UserResult user = validateAndGetUser(token);
        CustomUserDetails principal = new CustomUserDetails(user, null);
        UsernamePasswordAuthenticationToken authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal,
                null,
                principal.getAuthorities()
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private UserResult validateAndGetUser(String token) {
        try {
            SignedJWT jwt = jwtTokenProvider.validate(token);
            Object claim = jwt.getJWTClaimsSet().getClaim("user");
            return objectMapper.convertValue(claim, UserResult.class);
        } catch (ParseException | NullPointerException exception) {
            throw new InvalidJwtException("유효하지 않은 JWT payload", exception);
        }
    }
}
