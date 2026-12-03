package com.sprint.mission.discodeit.adapter.out.security;

import com.sprint.mission.discodeit.adapter.in.web.common.security.jwt.InvalidJwtException;
import com.sprint.mission.discodeit.adapter.in.web.common.security.jwt.JwtInformation;
import com.sprint.mission.discodeit.adapter.in.web.common.security.jwt.JwtRegistry;
import com.sprint.mission.discodeit.adapter.in.web.common.security.jwt.JwtTokenProvider;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserResult;
import com.sprint.mission.discodeit.core.application.user.port.out.AuthenticationTokenPort;
import com.sprint.mission.discodeit.core.application.user.port.out.dto.response.RefreshTokenResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuthenticationTokenAdapter implements AuthenticationTokenPort {

    private final JwtTokenProvider jwtTokenProvider;
    private final JwtRegistry jwtRegistry;

    @Override
    public RefreshTokenResult refresh(String refreshToken) {
        UserResult user = jwtTokenProvider.validate(refreshToken);
        if (!jwtRegistry.hasActiveJwtInformationByRefreshToken(refreshToken)) {
            throw new InvalidJwtException("활성 상태가 아닌 리프레시 토큰");
        }

        String accessToken = jwtTokenProvider.generateAccessToken(user);
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(user);
        jwtRegistry.rotateJwtInformation(refreshToken, JwtInformation.of(user, accessToken, newRefreshToken));
        return RefreshTokenResult.of(user, accessToken, newRefreshToken);
    }
}
