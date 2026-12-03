package com.sprint.mission.discodeit.core.application.user.port.in;

import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.JwtResult;

public interface RefreshTokenUseCase {
    JwtResult refreshToken(String refreshToken);
}
