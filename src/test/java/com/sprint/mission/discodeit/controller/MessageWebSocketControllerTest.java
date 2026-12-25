package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.service.MessageService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verify;


@ExtendWith(MockitoExtension.class)
public class MessageWebSocketControllerTest {
    @Mock
    private MessageService messageService;

    @InjectMocks
    private MessageWebSocketController controller;

    @Test
    @DisplayName("STOMP로 받은 메시지는 첨부파일 없이 메시지 서비스로 생성한다")
    void sendMessage_CreatesMessageWithoutAttachments() {
        MessageCreateRequest request = new MessageCreateRequest("안녕", UUID.randomUUID(), UUID.randomUUID());

        controller.sendMessage(request);

        verify(messageService).create(request, List.of());
    }
}
