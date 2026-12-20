package com.sprint.mission.discodeit.adapter.in.web.common.security.jwt;

import com.sprint.mission.discodeit.adapter.in.web.common.security.principal.CustomUserDetails;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserResult;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JwtAuthenticator {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenProvider jwtTokenProvider;
    private final JwtRegistry jwtRegistry;

    public Optional<UsernamePasswordAuthenticationToken> authenticateBearer(@Nullable String authorization) {
        if (!StringUtils.hasText(authorization)
                || !authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            return Optional.empty();
        }

        String token = authorization.substring(BEARER_PREFIX.length()).strip();
        UserResult user = jwtTokenProvider.validate(token);
        if (!jwtRegistry.hasActiveJwtInformationByAccessToken(token)) {
            throw new InvalidJwtException("활성 상태가 아닌 액세스 토큰");
        }

        CustomUserDetails principal = new CustomUserDetails(user, null);
        return Optional.of(UsernamePasswordAuthenticationToken.authenticated(
                principal,
                null,
                principal.getAuthorities()
        ));
    }
}
