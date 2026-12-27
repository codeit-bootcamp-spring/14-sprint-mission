package com.sprint.mission.discodeit.message.adapter.websocket;

import com.sprint.mission.discodeit.common.websocket.WebSocketDestination;
import com.sprint.mission.discodeit.message.application.dto.MessageDto;
import com.sprint.mission.discodeit.message.application.event.MessageCreatedEvent;
import com.sprint.mission.discodeit.message.application.provided.query.MessageFinder;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Controller
@RequiredArgsConstructor
public class WebSocketRequiredEventListener {

  private final SimpMessagingTemplate messagingTemplate;
  private final MessageFinder messageFinder;

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void on(MessageCreatedEvent event) {
    MessageDto messageDto = messageFinder.getById(event.messageId());

    String destination = WebSocketDestination.channelMessages(event.channelId());

    messagingTemplate.convertAndSend(destination, messageDto);

  }
}
