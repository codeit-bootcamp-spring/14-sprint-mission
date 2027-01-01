package com.sprint.mission.discodeit.event.kafka;

import com.sprint.mission.discodeit.repository.sse.SseMessage;
import com.sprint.mission.discodeit.service.SseService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class SseMessageTopicListener {

    private final SseService sseService;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = SseService.SSE_TOPIC,
            groupId = "${discodeit.kafka.instance-group-id}-sse",
            properties = "auto.offset.reset=latest"
    )
    public void onSseMessage(String kafkaEvent) {
        SseMessage message = objectMapper.readValue(kafkaEvent, SseMessage.class);
        sseService.deliver(message);
    }
}