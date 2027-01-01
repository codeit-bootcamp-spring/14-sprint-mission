package com.sprint.mission.discodeit.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.sprint.mission.discodeit.repository.sse.SseEmitterRepository;
import com.sprint.mission.discodeit.repository.sse.SseMessage;
import com.sprint.mission.discodeit.repository.sse.SseMessageRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tools.jackson.databind.json.JsonMapper;

class SseServiceTest {

    private final SseEmitterRepository emitterRepository = new SseEmitterRepository();
    private final SseMessageRepository messageRepository = new SseMessageRepository();
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
    private final SseService sseService = new SseService(
            emitterRepository, messageRepository, kafkaTemplate, JsonMapper.builder().build());

    @Test
    @DisplayName("connect하면 사용자의 연결이 저장소에 등록된다")
    void connect_SavesEmitter() {
        UUID userId = UUID.randomUUID();

        SseEmitter emitter = sseService.connect(userId, null);

        assertThat(emitterRepository.findAllByReceiverId(userId)).containsExactly(emitter);
    }

    @Test
    @DisplayName("send는 직접 보내지 않고 Kafka SSE 토픽으로 발행한다")
    void send_PublishesToKafka() {
        sseService.send(List.of(UUID.randomUUID()), "test.event", "data");

        verify(kafkaTemplate).send(eq(SseService.SSE_TOPIC), anyString());
    }

    @Test
    @DisplayName("끊긴 연결로 deliver하면 저장소에서 제거된다")
    void deliver_CompletedEmitter_RemovedFromRepository() {
        UUID userId = UUID.randomUUID();
        SseEmitter emitter = sseService.connect(userId, null);
        emitter.complete();

        sseService.deliver(SseMessage.of(List.of(userId), "test.event", "data"));

        assertThat(emitterRepository.findAllByReceiverId(userId)).isEmpty();
    }
}