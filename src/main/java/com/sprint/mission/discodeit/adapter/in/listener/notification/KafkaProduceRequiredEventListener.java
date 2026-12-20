package com.sprint.mission.discodeit.adapter.in.listener.notification;

import com.sprint.mission.discodeit.core.application.binarycontent.event.BinaryContentUploadFailedEvent;
import com.sprint.mission.discodeit.core.application.user.event.RoleUpdatedEvent;
import com.sprint.mission.discodeit.core.domain.message.MessageCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

@Async
@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaProduceRequiredEventListener {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @TransactionalEventListener
    public void on(MessageCreatedEvent event) {
        String topic = "discodeit.MessageCreatedEvent";
        String payload = objectMapper.writeValueAsString(event);
        kafkaTemplate.send(topic, payload);
        log(topic, event);
    }

    @TransactionalEventListener
    public void on(RoleUpdatedEvent event) {
        String topic = "discodeit.RoleUpdatedEvent";
        String payload = objectMapper.writeValueAsString(event);
        kafkaTemplate.send(topic, payload);
        log(topic, event);
    }

    @TransactionalEventListener
    public void on(BinaryContentUploadFailedEvent event) {
        String topic = "discodeit.BinaryContentUploadFailedEvent";
        String payload = objectMapper.writeValueAsString(event);
        kafkaTemplate.send(topic, payload);
        log(topic, event);
    }

    private void log(String topic, Object event) {
        log.info("[Kafka 이벤트 발행] topic: {} event:{}", topic, event);
    }
}
