package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.auth.UserRoleUpdateRequest;
import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.security.JwtInformation;

public interface AuthService {
    UserDto updateRole(UserRoleUpdateRequest request);

    JwtInformation refresh(String refreshToken);
}
