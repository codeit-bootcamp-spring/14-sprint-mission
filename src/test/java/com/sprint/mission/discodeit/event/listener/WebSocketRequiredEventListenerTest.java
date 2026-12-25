package com.sprint.mission.discodeit.event.listener;

import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.event.message.MessageCreatedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class WebSocketRequiredEventListenerTest {
    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private WebSocketRequiredEventListener listener;

    @Test
    @DisplayName("메시지 생성 이벤트를 받으면 해당 채널 구독 주소로 메시지를 보낸다")
    void handleMessage_SendsToChannelDestination() {
        UUID channelId = UUID.randomUUID();
        MessageDto message = new MessageDto(UUID.randomUUID(), Instant.now(), null,
                "안녕", channelId, null, List.of());
        MessageCreatedEvent event = new MessageCreatedEvent(message, message.createdAt());

        listener.handleMessage(event);

        verify(messagingTemplate)
                .convertAndSend("/sub/channels." + channelId + ".messages", message);
    }
}
