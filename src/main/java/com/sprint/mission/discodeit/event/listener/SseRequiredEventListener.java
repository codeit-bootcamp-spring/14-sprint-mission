package com.sprint.mission.discodeit.event.listener;

import com.sprint.mission.discodeit.dto.user.UserResponseDto;
import com.sprint.mission.discodeit.event.SseEvent;
import com.sprint.mission.discodeit.event.UserLoginStatusChangedEvent;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.security.jwt.JwtRegistry;
import com.sprint.mission.discodeit.sse.SseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class SseRequiredEventListener {

    private final SseService sseService;
    private final UserRepository userRepository;
    private final JwtRegistry jwtRegistry;

    // 커밋 후 전송. 트랜잭션 밖에서 발행되면(fallbackExecution) 바로 전송
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(SseEvent event) {
        if (event.receiverIds() == null) {
            sseService.broadcast(event.eventName(), event.data());
        } else {
            sseService.send(event.receiverIds(), event.eventName(), event.data());
        }
    }

    // 로그인/로그아웃 → 최신 사용자 정보(online 포함)를 조회해서 전체에 전송
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void on(UserLoginStatusChangedEvent event) {
        userRepository.findById(event.userId()).ifPresent(user -> {
            boolean online = jwtRegistry.hasActiveJwtInformationByUserId(user.getId());
            sseService.broadcast("users.updated", UserResponseDto.from(user, online));
        });
    }
}