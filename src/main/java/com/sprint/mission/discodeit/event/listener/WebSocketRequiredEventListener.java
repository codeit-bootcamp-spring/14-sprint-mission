package com.sprint.mission.discodeit.event.listener;

import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.event.message.MessageCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketRequiredEventListener {
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "discodeit.MessageCreatedEvent",
            groupId = "${discodeit.kafka.instance-group-id}-websocket",
            properties = "auto.offset.reset=latest"
    )
    public void handleMessage(String kafkaEvent) {
        MessageCreatedEvent event = objectMapper.readValue(kafkaEvent, MessageCreatedEvent.class);
        MessageDto message = event.getData();
        String destination = "/sub/channels." + message.channelId() + ".messages";

        messagingTemplate.convertAndSend(destination, message);
        log.debug("Websocket 메시지 전송: destination={}, messageId={}", destination, message.id());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleMessage(MessageCreatedEvent event) {
        MessageDto message = event.getData();
        String destination = "/sub/channels." + message.channelId() + ".messages";

        messagingTemplate.convertAndSend(destination, message);
        log.debug("WebSocket 메시지 전송: destination={}, messageId={}", destination, message.id());

    }
}
