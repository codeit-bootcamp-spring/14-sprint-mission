package com.sprint.mission.discodeit.adapter.in.listener.message;

import com.sprint.mission.discodeit.adapter.in.web.controller.message.dto.MessageResponseDto;
import com.sprint.mission.discodeit.core.domain.message.MessageCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class WebSocketRequiredEventListener {

    private final SimpMessagingTemplate messagingTemplate;

    @TransactionalEventListener
    public void handleMessage(MessageCreatedEvent event) {
        String destination = "/sub/channels.%s.messages".formatted(event.channelId());
        messagingTemplate.convertAndSend(destination, MessageResponseDto.from(event.message()));
    }
}
