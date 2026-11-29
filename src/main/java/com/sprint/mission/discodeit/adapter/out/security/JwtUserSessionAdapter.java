package com.sprint.mission.discodeit.adapter.out.security;

import com.sprint.mission.discodeit.adapter.in.web.common.security.jwt.JwtRegistry;
import com.sprint.mission.discodeit.core.application.user.port.out.UserSessionPort;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Primary
@Component
@RequiredArgsConstructor
public class JwtUserSessionAdapter implements UserSessionPort {

    private final JwtRegistry registry;

    @Override
    public boolean isOnline(UUID userId) {
        return registry.hasActiveJwtInformationByUserId(userId);
    }

    @Override
    public void expireSessions(UUID userId) {
        registry.invalidateJwtInformationByUserId(userId);
    }
}
