package com.sprint.mission.discodeit.core.application.user.port.in.dto.response;

import com.sprint.mission.discodeit.core.application.user.port.out.dto.response.RefreshTokenResult;

public record JwtResult(UserResult user,
                        String accessToken,
                        String refreshToken) {
    public static JwtResult of(RefreshTokenResult result) {
        return new JwtResult(
                result.user(),
                result.accessToken(),
                result.refreshToken()
        );
    }
}
