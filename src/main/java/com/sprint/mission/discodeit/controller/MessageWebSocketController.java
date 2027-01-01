package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.security.DiscodeitUserDetails;
import com.sprint.mission.discodeit.service.MessageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.util.List;
import java.util.UUID;

/**
 * 첨부파일이 없는 텍스트 메시지를 STOMP로 받는다.
 * 작성자는 요청 본문의 authorId가 아니라 CONNECT 때 인증된 사용자로 정한다. (사칭 방지)
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class MessageWebSocketController {
    private final MessageService messageService;

    @MessageMapping("/messages")
    public void sendMessage(@Payload @Valid MessageCreateRequest request,
                            Authentication authentication) {
        UUID loginUserId = ((DiscodeitUserDetails) authentication.getPrincipal()).getUserDto().id();

        if (!loginUserId.equals(request.authorId())) {
            log.warn("WebSocket 메시지 작성자 불일치: 요청 authorId={}, 로그인 사용자={}",
                    request.authorId(), loginUserId);
        }

        MessageCreateRequest safeRequest =
                new MessageCreateRequest(request.content(), request.channelId(), loginUserId);
        messageService.create(safeRequest, List.of());
    }
}