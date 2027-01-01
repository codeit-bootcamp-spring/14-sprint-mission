package com.sprint.mission.discodeit.event.kafka;

import com.sprint.mission.discodeit.repository.sse.SseMessage;
import com.sprint.mission.discodeit.service.SseService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SseMessageTopicListenerTest {

    private final SseService sseService = mock(SseService.class);
    private final ObjectMapper objectMapper = JsonMapper.builder().build();
    private final SseMessageTopicListener listener = new SseMessageTopicListener(sseService, objectMapper);

    @Test
    @DisplayName("Kafka로 받은 SSE 메시지를 복원해서 deliver로 넘긴다")
    void onSseMessage_DeliversMessage() {
        UUID receiverId = UUID.randomUUID();
        SseMessage original = SseMessage.of(List.of(receiverId), "notifications.created", Map.of("title", "hi"));

        listener.onSseMessage(objectMapper.writeValueAsString(original));

        verify(sseService).deliver(argThat(message ->
                message.id().equals(original.id())
                        && message.eventName().equals("notifications.created")
                        && message.isReceivable(receiverId)
                        && !message.broadcast()));
    }
}