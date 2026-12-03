package com.sprint.mission.discodeit.service.IService;

import com.sprint.mission.discodeit.dto.jwt.TokenRefreshResult;

public interface AuthService {
    TokenRefreshResult refresh(String refreshToken);

}
