package com.sprint.mission.discodeit.core.application.user.service;

import com.sprint.mission.discodeit.core.application.user.port.in.UserAuthenticationUseCase;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserAuthenticationResult;
import com.sprint.mission.discodeit.core.application.user.port.out.UserPort;
import com.sprint.mission.discodeit.core.common.annotation.ApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@ApplicationService
@RequiredArgsConstructor
public class UserAuthenticationApplication implements UserAuthenticationUseCase {
    private final UserPort users;
    private final UserResultAssembler userResultAssembler;

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAuthenticationResult> findUserForAuthentication(String username) {
        return users.findByUsername(username)
                .map(user -> new UserAuthenticationResult(
                        userResultAssembler.toResult(user),
                        user.getPassword()
                ));
    }
}
