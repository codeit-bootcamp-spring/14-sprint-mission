package com.sprint.mission.discodeit.core.application.user.port.in;

import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserAuthenticationResult;
import jakarta.validation.constraints.NotNull;

import java.util.Optional;

public interface UserAuthenticationUseCase {
    Optional<UserAuthenticationResult> findUserForAuthentication(@NotNull String username);
}
