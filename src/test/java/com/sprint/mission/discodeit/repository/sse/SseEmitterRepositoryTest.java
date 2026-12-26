package com.sprint.mission.discodeit.repository.sse;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

class SseEmitterRepositoryTest {

    private final SseEmitterRepository repository = new SseEmitterRepository();
    private final UUID userId = UUID.randomUUID();

    @Test
    @DisplayName("한 사용자가 여러 연결(탭)을 가질 수 있다")
    void save_MultipleEmittersPerUser() {
        SseEmitter tab1 = repository.save(userId, new SseEmitter());
        SseEmitter tab2 = repository.save(userId, new SseEmitter());

        assertThat(repository.findAllByReceiverId(userId)).containsExactly(tab1, tab2);
    }

    @Test
    @DisplayName("마지막 연결을 지우면 사용자 키도 함께 사라진다")
    void delete_LastEmitter_RemovesKey() {
        SseEmitter emitter = repository.save(userId, new SseEmitter());

        repository.delete(userId, emitter);

        assertThat(repository.findAllByReceiverId(userId)).isEmpty();
        assertThat(repository.findAll()).doesNotContainKey(userId);
    }
}