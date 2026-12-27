package com.sprint.mission.discodeit.message.adapter.websocket;

import com.sprint.mission.discodeit.auth.adapter.security.CustomUserDetails;
import com.sprint.mission.discodeit.common.exception.DiscodeitRuntimeException;
import com.sprint.mission.discodeit.common.exception.ErrorCode;
import com.sprint.mission.discodeit.common.websocket.WebSocketDestination;
import com.sprint.mission.discodeit.message.adapter.api.request.MessageCreateRequest;
import com.sprint.mission.discodeit.message.application.provided.command.MessageRegister;
import com.sprint.mission.discodeit.message.application.provided.command.RegisterMessageCommand;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class MessageWebSocketController {

  private final MessageRegister messageRegister;

  @MessageMapping(WebSocketDestination.MESSAGES)
  public void send(MessageCreateRequest request, Principal principal) {
    if (!(principal instanceof Authentication authentication)
        || !authentication.isAuthenticated()
        || !(authentication.getPrincipal() instanceof CustomUserDetails user)) {
      throw new DiscodeitRuntimeException(ErrorCode.INVALID_INFO);
    }

    RegisterMessageCommand command = RegisterMessageCommand.to(
        user.getUserId(),
        request.channelId(),
        request.content(),
        List.of()
    );

    messageRegister.register(command);
  }
}
