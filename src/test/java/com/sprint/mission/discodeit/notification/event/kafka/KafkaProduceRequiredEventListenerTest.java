package com.sprint.mission.discodeit.notification.event.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.lenient;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import com.sprint.mission.discodeit.notification.event.MessageCreatedEvent;
import com.sprint.mission.discodeit.notification.event.RoleUpdatedEvent;
import com.sprint.mission.discodeit.notification.event.S3UploadFailedEvent;
import com.sprint.mission.discodeit.user.domain.Role;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Spring 이벤트를 Kafka로 보내는 리스너를 따로 떼어 본다.
 * Kafka는 가짜(KafkaTemplate mock)로 두고, "어느 토픽에 어떤 JSON을 보냈는가"만 확인한다.
 */
@ExtendWith(MockitoExtension.class)
class KafkaProduceRequiredEventListenerTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private KafkaProduceRequiredEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new KafkaProduceRequiredEventListener(kafkaTemplate, objectMapper);
        lenient().when(kafkaTemplate.send(anyString(), anyString()))
            .thenReturn(CompletableFuture.completedFuture(null));
    }

    private String sentPayload(String topic) {
        ArgumentCaptor<String> payload = ArgumentCaptor.forClass(String.class);
        then(kafkaTemplate).should().send(eq(topic), payload.capture());
        return payload.getValue();
    }

    @Test
    @DisplayName("메시지 등록 이벤트 - discodeit.MessageCreatedEvent 토픽에 JSON으로 보낸다")
    void onMessageCreatedEvent() {
        MessageCreatedEvent event = new MessageCreatedEvent(
            UUID.randomUUID(), "공지", UUID.randomUUID(), "kim", "안녕하세요");

        listener.on(event);

        String payload = sentPayload("discodeit.MessageCreatedEvent");
        // 받는 쪽에서 같은 이벤트로 되돌릴 수 있어야 한다
        assertThat(objectMapper.readValue(payload, MessageCreatedEvent.class)).isEqualTo(event);
    }

    @Test
    @DisplayName("권한 변경 이벤트 - discodeit.RoleUpdatedEvent 토픽에 JSON으로 보낸다")
    void onRoleUpdatedEvent() {
        RoleUpdatedEvent event = new RoleUpdatedEvent(UUID.randomUUID(), Role.USER, Role.ADMIN);

        listener.on(event);

        String payload = sentPayload("discodeit.RoleUpdatedEvent");
        assertThat(objectMapper.readValue(payload, RoleUpdatedEvent.class)).isEqualTo(event);
    }

    @Test
    @DisplayName("S3 업로드 실패 이벤트 - discodeit.S3UploadFailedEvent 토픽에 JSON으로 보낸다")
    void onS3UploadFailedEvent() {
        S3UploadFailedEvent event = new S3UploadFailedEvent(UUID.randomUUID(), "req-1234", "S3 연결 실패");

        listener.on(event);

        String payload = sentPayload("discodeit.S3UploadFailedEvent");
        assertThat(objectMapper.readValue(payload, S3UploadFailedEvent.class)).isEqualTo(event);
    }

    @Test
    @DisplayName("Kafka 전송이 실패해도 예외를 밖으로 던지지 않는다 (로그만 남긴다)")
    void sendFails_doesNotThrow() {
        given(kafkaTemplate.send(anyString(), anyString()))
            .willReturn(CompletableFuture.failedFuture(new RuntimeException("브로커 연결 실패")));

        listener.on(new RoleUpdatedEvent(UUID.randomUUID(), Role.USER, Role.ADMIN));

        then(kafkaTemplate).should().send(eq("discodeit.RoleUpdatedEvent"), anyString());
    }
}
