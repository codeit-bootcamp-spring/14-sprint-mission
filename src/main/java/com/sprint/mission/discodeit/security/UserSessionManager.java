package com.sprint.mission.discodeit.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * SessionRegistry 조회를 한 곳에 모은 클래스
 * 온라인 판단과 세션 만료가 같은 기준(DiscodeitUserDetails의 userId0)을 쓰도록 한다.
 */
@Component
@RequiredArgsConstructor
public class UserSessionManager {
    private final SessionRegistry sessionRegistry;

    /** 살아있는 세션이 하나라도 있는 사용자 id 목록(목록 조회 시 한 번만 계산해서 재사용) */
    public Set<UUID> getOnlineUserIds() {
        return principals()
                .filter(principal -> !sessionRegistry.getAllSessions(principal, false).isEmpty())
                .map(principal -> principal.getUserDto().id())
                .collect(Collectors.toSet());
    }

    public boolean isOnline(UUID userId) {
        return principalsOf(userId)
                .anyMatch(principal -> !sessionRegistry.getAllSessions(principal, false).isEmpty());
    }

    /** 해당 사용자의 모든 세션을 만료시킵니다. (다음 사용자부터 401) */
    public void exprieSessions(UUID userId) {
        principalsOf(userId)
                .flatMap(principal -> sessionRegistry.getAllSessions(principal, false).stream())
                .forEach(SessionInformation::expireNow);
    }

    private Stream<DiscodeitUserDetails> principals() {
        return sessionRegistry.getAllPrincipals().stream()
                .filter(DiscodeitUserDetails.class::isInstance)
                .map(DiscodeitUserDetails.class::cast);
    }

    private Stream<DiscodeitUserDetails> principalsOf(UUID userId) {
        return principals().filter(principal -> principal.getUserDto().id().equals(userId));
    }
}
