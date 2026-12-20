package com.sprint.mission.discodeit.adapter.in.listener.notification;

import com.sprint.mission.discodeit.core.application.binarycontent.event.BinaryContentUploadFailedEvent;
import com.sprint.mission.discodeit.core.application.notification.port.in.NotificationUseCase;
import com.sprint.mission.discodeit.core.application.user.event.RoleUpdatedEvent;
import com.sprint.mission.discodeit.core.domain.message.MessageCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.Objects;
import java.util.function.Function;

@Async
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationRequiredEventListener {

    private static final String MESSAGE_CREATED_TOPIC = "discodeit.MessageCreatedEvent";
    private static final String ROLE_UPDATED_TOPIC = "discodeit.RoleUpdatedEvent";
    private static final String BINARY_CONTENT_UPLOAD_FAILED_TOPIC = "discodeit.BinaryContentUploadFailedEvent";

    private final NotificationUseCase useCase;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = MESSAGE_CREATED_TOPIC)
    public void onMessageCreatedEvent(String kafkaEvent) {
        processEvent(MESSAGE_CREATED_TOPIC, kafkaEvent, MessageCreatedEvent.class, event -> {
            String title = String.format("%s (#%s)", event.authorName(), event.channelName());
            String content = event.content();
            return useCase.createMessageNotifications(event.receiverIds(), event.channelId(), title, content);
        });
    }

    @KafkaListener(topics = ROLE_UPDATED_TOPIC)
    public void onRoleUpdated(String kafkaEvent) {
        processEvent(ROLE_UPDATED_TOPIC, kafkaEvent, RoleUpdatedEvent.class, event -> {
            String title = "권한이 변경되었습니다.";
            String content = String.format("%s -> %s", event.oldRole(), event.newRole());
            return useCase.createRoleChangeNotification(event.userId(), title, content);
        });
    }

    @KafkaListener(topics = BINARY_CONTENT_UPLOAD_FAILED_TOPIC)
    public void onBinaryContentUploadFailed(String kafkaEvent) {
        processEvent(BINARY_CONTENT_UPLOAD_FAILED_TOPIC, kafkaEvent, BinaryContentUploadFailedEvent.class, event -> {
            String title = "S3 업로드 실패";
            String content = """
                    RequestId: %s
                    BinaryContentId: %s
                    Error: %s"""
                    .formatted(
                            Objects.toString(event.requestId(), "-"),
                            event.binaryContentId(),
                            event.message()
                    );
            return useCase.createUploadFailedNotificationForAdmin(title, content);
        });
    }

    private <T> void processEvent(String topic, String payload, Class<T> eventType, Function<T, ?> handler) {
        try {
            T event = objectMapper.readValue(payload, eventType);
            Object result = handler.apply(event);
            log.info("[Kafka 이벤트 처리 완료] event={}, result={}", event, result);
        } catch (JacksonException cause) {
            KafkaEventProcessingException exception = new KafkaEventProcessingException(topic, cause);
            log.error(exception.getMessage(), exception);
            throw exception;
        }
    }
}
