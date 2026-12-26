package com.sprint.mission.discodeit.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.sprint.mission.discodeit.repository.sse.SseEmitterRepository;
import com.sprint.mission.discodeit.repository.sse.SseMessageRepository;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

class SseServiceTest {

    private final SseEmitterRepository emitterRepository = new SseEmitterRepository();
    private final SseMessageRepository messageRepository = new SseMessageRepository();
    private final SseService sseService = new SseService(emitterRepository, messageRepository);

    @Test
    @DisplayName("connect하면 사용자의 연결이 저장소에 등록된다")
    void connect_SavesEmitter() {
        UUID userId = UUID.randomUUID();

        SseEmitter emitter = sseService.connect(userId, null);

        assertThat(emitterRepository.findAllByReceiverId(userId)).containsExactly(emitter);
    }

    @Test
    @DisplayName("끊긴 연결로 보내면 저장소에서 제거된다")
    void send_CompletedEmitter_RemovedFromRepository() {
        // given: 연결 후 바로 종료된(끊긴) emitter
        UUID userId = UUID.randomUUID();
        SseEmitter emitter = sseService.connect(userId, null);
        emitter.complete();

        // when
        sseService.send(java.util.List.of(userId), "test.event", "data");

        // then
        assertThat(emitterRepository.findAllByReceiverId(userId)).isEmpty();
    }
}