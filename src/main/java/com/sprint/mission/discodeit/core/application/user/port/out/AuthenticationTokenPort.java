package com.sprint.mission.discodeit.core.application.user.port.out;

import com.sprint.mission.discodeit.core.application.user.port.out.dto.response.RefreshTokenResult;


public interface AuthenticationTokenPort {
    RefreshTokenResult refresh(String refreshToken);
}
