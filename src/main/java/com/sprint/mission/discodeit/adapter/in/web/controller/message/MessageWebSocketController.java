package com.sprint.mission.discodeit.adapter.in.web.controller.message;

import com.sprint.mission.discodeit.adapter.in.web.controller.message.dto.MessageCreateRequest;
import com.sprint.mission.discodeit.adapter.in.web.controller.message.dto.MessageResponseDto;
import com.sprint.mission.discodeit.core.application.message.port.in.MessageUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

import java.util.Collections;

@Controller
@RequiredArgsConstructor
public class MessageWebSocketController {

    private final MessageUseCase useCase;

    @MessageMapping("/messages")
    public MessageResponseDto createMessage(@Valid MessageCreateRequest request) {
        return MessageResponseDto.from(
                useCase.createMessage(
                        request.content(),
                        request.channelId(),
                        request.authorId(),
                        Collections.emptyList()
                )
        );
    }
}
