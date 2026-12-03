package com.sprint.mission.discodeit.adapter.in.web.common.security.jwt;

import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserResult;

import java.util.UUID;

public record JwtInformation(UserResult user,
                             String accessToken,
                             String refreshToken) {
    public static JwtInformation of(UserResult user,
                                    String accessToken,
                                    String refreshToken) {
        return new JwtInformation(user, accessToken, refreshToken);
    }

    public void rotate(String accessToken, String refreshToken) {

    }

    public UUID getUserId() {
        return user.id();
    }
}
