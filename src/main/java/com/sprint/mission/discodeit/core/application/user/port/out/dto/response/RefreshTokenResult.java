package com.sprint.mission.discodeit.core.application.user.port.out.dto.response;

import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserResult;

public record RefreshTokenResult(UserResult user,
                                 String accessToken,
                                 String refreshToken) {
    public static RefreshTokenResult of(UserResult user,
                                        String accessToken,
                                        String refreshToken) {
        return new RefreshTokenResult(user, accessToken, refreshToken);
    }
}
