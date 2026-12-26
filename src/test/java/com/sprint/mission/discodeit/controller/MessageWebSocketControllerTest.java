package com.sprint.mission.discodeit.controller;

import static org.mockito.Mockito.verify;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.entity.Role;
import com.sprint.mission.discodeit.security.DiscodeitUserDetails;
import com.sprint.mission.discodeit.service.MessageService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

@ExtendWith(MockitoExtension.class)
class MessageWebSocketControllerTest {

    @Mock
    private MessageService messageService;

    @InjectMocks
    private MessageWebSocketController controller;

    @Test
    @DisplayName("STOMP로 받은 메시지는 로그인한 사용자를 작성자로 첨부파일 없이 생성한다")
    void sendMessage_UsesLoginUserAsAuthor() {
        // given
        UUID loginUserId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();   // 클라이언트가 사칭하려고 보낸 다른 사람 ID
        UUID channelId = UUID.randomUUID();
        Authentication authentication = authenticationOf(loginUserId);
        MessageCreateRequest request = new MessageCreateRequest("안녕", channelId, otherUserId);

        // when
        controller.sendMessage(request, authentication);

        // then: authorId가 로그인한 사용자로 바뀌어 저장된다
        verify(messageService).create(
                new MessageCreateRequest("안녕", channelId, loginUserId), List.of());
    }

    private Authentication authenticationOf(UUID userId) {
        UserDto userDto = new UserDto(userId, "alice", "alice@test.com", null, true, Role.USER);
        DiscodeitUserDetails userDetails = new DiscodeitUserDetails(userDto, "password");
        return new UsernamePasswordAuthenticationToken(userDetails, null,
                userDetails.getAuthorities());
    }
}