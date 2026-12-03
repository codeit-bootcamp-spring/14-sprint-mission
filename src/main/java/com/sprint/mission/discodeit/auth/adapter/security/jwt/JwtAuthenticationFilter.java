package com.sprint.mission.discodeit.auth.adapter.security.jwt;

import com.sprint.mission.discodeit.auth.adapter.security.CustomUserDetails;
import com.sprint.mission.discodeit.auth.adapter.security.CustomUserDetailsService;
import com.sprint.mission.discodeit.auth.adapter.security.jwt.JwtTokenProvider.TokenUse;
import com.sprint.mission.discodeit.auth.application.provided.JwtRegistry;
import com.sprint.mission.discodeit.common.exception.DiscodeitRuntimeException;
import com.sprint.mission.discodeit.common.exception.ErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

  private final JwtTokenProvider tokenProvider;
  private final CustomUserDetailsService userDetailsService;
  private final JwtRegistry jwtRegistry;

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {

    String header = request.getHeader(HttpHeaders.AUTHORIZATION);
    String prefix = "Bearer ";

    if (header == null || !header.regionMatches(true, 0, prefix, 0, prefix.length())) {
      filterChain.doFilter(request, response);
      return;
    }

    try {
      String token = header.substring(prefix.length());
      UUID userId = tokenProvider.verify(token, TokenUse.ACCESS);
      if (!jwtRegistry.hasActiveJwtInformationByAccessToken(userId, token)) {
        throw new DiscodeitRuntimeException(ErrorCode.INVALID_JWT);
      }

      CustomUserDetails principal = userDetailsService.loadUserById(userId);
      UsernamePasswordAuthenticationToken authenticated = UsernamePasswordAuthenticationToken.authenticated(
          principal, null,
          principal.getAuthorities());

      SecurityContext context = SecurityContextHolder.createEmptyContext();
      context.setAuthentication(authenticated);
      SecurityContextHolder.setContext(context);
    } catch (DiscodeitRuntimeException e) {
      if (e.getErrorCode() != ErrorCode.INVALID_JWT
          && e.getErrorCode() != ErrorCode.USER_NOT_FOUND) {
        throw e;
      }
      SecurityContextHolder.clearContext();
      response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
      return;
    }
    filterChain.doFilter(request, response);
  }
}
