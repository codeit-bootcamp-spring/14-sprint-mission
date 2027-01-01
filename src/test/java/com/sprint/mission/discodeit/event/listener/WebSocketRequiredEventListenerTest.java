package com.sprint.mission.discodeit.event.listener;

import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.event.message.MessageCreatedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class WebSocketRequiredEventListenerTest {

    private final SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
    private final ObjectMapper objectMapper = JsonMapper.builder().build();
    private final WebSocketRequiredEventListener listener =
            new WebSocketRequiredEventListener(messagingTemplate, objectMapper);

    @Test
    @DisplayName("Kafka로 받은 메시지 생성 이벤트를 해당 채널 구독 주소로 보낸다")
    void handleMessage_SendsToChannelDestination() {
        UUID channelId = UUID.randomUUID();
        MessageDto message = new MessageDto(UUID.randomUUID(), Instant.now(), null,
                "안녕", channelId, null, List.of());
        String kafkaEvent = objectMapper.writeValueAsString(
                new MessageCreatedEvent(message, message.createdAt()));

        listener.handleMessage(kafkaEvent);

        verify(messagingTemplate).convertAndSend(
                eq("/sub/channels." + channelId + ".messages"),
                argThat((MessageDto sent) -> sent.id().equals(message.id())));
    }
}