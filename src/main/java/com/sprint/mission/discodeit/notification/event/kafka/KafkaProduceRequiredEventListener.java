package com.sprint.mission.discodeit.notification.event.kafka;

import org.springframework.context.event.EventListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import com.sprint.mission.discodeit.notification.event.MessageCreatedEvent;
import com.sprint.mission.discodeit.notification.event.RoleUpdatedEvent;
import com.sprint.mission.discodeit.notification.event.S3UploadFailedEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaProduceRequiredEventListener {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Async
    @TransactionalEventListener
    public void on(MessageCreatedEvent event) {
        send("discodeit.MessageCreatedEvent", event);
    }

    @Async
    @TransactionalEventListener
    public void on(RoleUpdatedEvent event) {
        send("discodeit.RoleUpdatedEvent", event);
    }

    @Async
    @EventListener
    public void on(S3UploadFailedEvent event) {
        send("discodeit.S3UploadFailedEvent", event);
    }

    // 이벤트를 JSON 글자로 바꿔서 Kafka 토픽에 보낸다
    private void send(String topic, Object event) {
        String payload = objectMapper.writeValueAsString(event);
        kafkaTemplate.send(topic, payload).whenComplete((result, e) -> {
            if (e != null) {
                log.error("Kafka 이벤트 발행 실패 - topic = {}", topic, e);
            }
        });
        log.info("Kafka 이벤트 발행 - topic = {}", topic);
    }
}
