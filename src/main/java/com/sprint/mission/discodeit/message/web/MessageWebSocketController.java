package com.sprint.mission.discodeit.message.web;

import com.sprint.mission.discodeit.message.application.MessageFacade;
import com.sprint.mission.discodeit.message.web.dto.MessageCreateRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

@Slf4j
@Controller
@RequiredArgsConstructor
public class MessageWebSocketController {

    private final MessageFacade messageFacade;

    /* 클라가 /pub/messages 로 요청을 보내면 여기서 잡음
     * 서버 내부 로직 실행
     * 리스너와 동적주소를 사용하기 때문에 @SendTo 안씀 */
    @MessageMapping("/messages")
    public void sendMessage(@Payload MessageCreateRequest request) {
        messageFacade.create(request, List.of());
    }
}
