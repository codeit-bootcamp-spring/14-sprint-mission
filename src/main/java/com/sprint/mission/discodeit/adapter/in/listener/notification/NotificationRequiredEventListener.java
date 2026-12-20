package com.sprint.mission.discodeit.adapter.in.listener.notification;

import com.sprint.mission.discodeit.adapter.in.web.common.sse.SseService;
import com.sprint.mission.discodeit.adapter.in.web.controller.notification.dto.NotificationDto;
import com.sprint.mission.discodeit.core.application.binarycontent.event.BinaryContentUploadFailedEvent;
import com.sprint.mission.discodeit.core.application.notification.port.in.NotificationResult;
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

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

@Async
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationRequiredEventListener {

    private static final String MESSAGE_CREATED_TOPIC = "discodeit.MessageCreatedEvent";
    private static final String ROLE_UPDATED_TOPIC = "discodeit.RoleUpdatedEvent";
    private static final String BINARY_CONTENT_UPLOAD_FAILED_TOPIC = "discodeit.BinaryContentUploadFailedEvent";
    private static final String NOTIFICATION_CREATED_EVENT = "notifications.created";

    private final NotificationUseCase useCase;
    private final ObjectMapper objectMapper;
    private final SseService sseService;

    @KafkaListener(topics = MESSAGE_CREATED_TOPIC)
    public void onMessageCreatedEvent(String kafkaEvent) {
        processEvent(MESSAGE_CREATED_TOPIC, kafkaEvent, MessageCreatedEvent.class, event -> {
            String title = String.format("%s (#%s)", event.authorName(), event.channelName());
            return useCase.createMessageNotifications(event.receiverIds(), event.channelId(), title, event.content());
        });
    }

    @KafkaListener(topics = ROLE_UPDATED_TOPIC)
    public void onRoleUpdated(String kafkaEvent) {
        processEvent(ROLE_UPDATED_TOPIC, kafkaEvent, RoleUpdatedEvent.class, event -> {
            String title = "권한이 변경되었습니다.";
            String content = String.format("%s -> %s", event.oldRole(), event.newRole());
            return List.of(useCase.createRoleChangeNotification(event.userId(), title, content));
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
                    .formatted(Objects.toString(event.requestId(), "-"), event.binaryContentId(), event.message());
            return useCase.createUploadFailedNotificationForAdmin(title, content);
        });
    }

    private <T> void processEvent(String topic, String payload, Class<T> eventType,
                                  Function<T, List<NotificationResult>> handler) {
        List<NotificationResult> savedNotifications = createNotifications(topic, payload, eventType, handler);
        savedNotifications.forEach(notification ->
                sseService.send(Set.of(notification.receiverId()), NOTIFICATION_CREATED_EVENT,
                        NotificationDto.from(notification)));
    }

    private <T> List<NotificationResult> createNotifications(String topic, String payload, Class<T> eventType,
                                                            Function<T, List<NotificationResult>> handler) {
        T event;
        try {
            event = objectMapper.readValue(payload, eventType);
        } catch (JacksonException cause) {
            KafkaEventProcessingException exception = new KafkaEventProcessingException(topic, cause);
            log.error(exception.getMessage(), exception);
            throw exception;
        }

        List<NotificationResult> savedNotifications = handler.apply(event);
        log.info("[Kafka 이벤트 처리 완료] event={}, result={}", event, savedNotifications);
        return savedNotifications;
    }
}
