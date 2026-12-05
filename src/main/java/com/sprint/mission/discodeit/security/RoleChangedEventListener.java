package com.sprint.mission.discodeit.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 권한 변경이 DB에 커밋된 뒤에만 세션을 만료시킵니다.
 * 트랜잭션 안에서 바로 만료시키면, 커밋이 실패(롤백) 해도 사용자는 이미 로그아웃된 상태가 됩니다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoleChangedEventListener {
    private final UserSessionManager userSessionManager;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRoleChanged(RoleChangedEvent event) {
        userSessionManager.expireSessions(event.userId());
        //감사 로그: 누가, 누구의 권한을, 무엇에서 무엇으로 바꿨는지
        log.info("[AUDIT] 권한 변경: requesterId={}, userId={} {}-> {}, 대상 세션 만료",
                event.requesterId(), event.userId(), event.oldRole(), event.newRole());
    }
}
