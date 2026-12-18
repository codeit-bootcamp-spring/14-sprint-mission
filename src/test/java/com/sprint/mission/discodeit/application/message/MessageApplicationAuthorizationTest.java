package com.sprint.mission.discodeit.application.message;

import com.sprint.mission.discodeit.adapter.in.web.common.security.MethodSecurityTestConfig;
import com.sprint.mission.discodeit.core.application.binarycontent.port.out.BinaryContentEventPublisher;
import com.sprint.mission.discodeit.core.application.binarycontent.port.out.BinaryContentPort;
import com.sprint.mission.discodeit.core.application.channel.port.out.ChannelPort;
import com.sprint.mission.discodeit.core.application.message.port.in.MessageUseCase;
import com.sprint.mission.discodeit.core.application.message.port.out.MessageEventPublisher;
import com.sprint.mission.discodeit.core.application.message.port.out.MessagePort;
import com.sprint.mission.discodeit.core.application.message.service.MessageApplication;
import com.sprint.mission.discodeit.core.application.message.service.MessageResultAssembler;
import com.sprint.mission.discodeit.core.application.readstatus.port.out.ReadStatusPort;
import com.sprint.mission.discodeit.core.application.user.port.out.UserPort;
import com.sprint.mission.discodeit.core.application.user.port.out.UserSessionPort;
import com.sprint.mission.discodeit.core.application.user.service.UserResultAssembler;
import com.sprint.mission.discodeit.core.domain.channel.Channel;
import com.sprint.mission.discodeit.core.domain.message.Message;
import com.sprint.mission.discodeit.core.domain.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static com.sprint.mission.discodeit.adapter.in.web.common.security.MethodSecurityTestConfig.authenticateAsUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@SpringJUnitConfig({MethodSecurityTestConfig.class, MessageApplication.class,
        MessageResultAssembler.class, UserResultAssembler.class})
@MockitoBean(types = {UserSessionPort.class, ReadStatusPort.class, BinaryContentPort.class,
        BinaryContentEventPublisher.class, MessageEventPublisher.class})
class MessageApplicationAuthorizationTest {
    @Autowired
    private MessageUseCase application;

    @MockitoBean
    private MessagePort messages;
    @MockitoBean
    private ChannelPort channels;
    @MockitoBean
    private UserPort users;

    private final UUID userId = UUID.randomUUID();
    private final UUID otherUserId = UUID.randomUUID();
    private final UUID channelId = UUID.randomUUID();
    private final UUID messageId = UUID.randomUUID();

    @BeforeEach
    void authenticate() {
        authenticateAsUser(userId);
    }

    @Test
    void createMessageAllowsMatchingUserId() {
        when(users.get(userId)).thenReturn(createAuthor());
        when(channels.get(channelId)).thenReturn(Channel.createPublicChannel("public", null));
        when(messages.save(any(Message.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(application.createMessage("hello", channelId, userId, List.of()).author().id())
                .isEqualTo(userId);
    }

    @Test
    void createMessageDeniesMismatchedUserId() {
        assertThatThrownBy(() -> application.createMessage("hello", channelId, otherUserId, List.of()))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(users, channels, messages);
    }

    @Test
    void updateMessageAllowsMatchingUserId() {
        when(messages.get(messageId)).thenReturn(createMessage());

        assertThat(application.updateMessage(messageId, "updated", userId).content()).isEqualTo("updated");
    }

    @Test
    void updateMessageDeniesMismatchedUserIdBeforeLookingUpMessage() {
        assertThatThrownBy(() -> application.updateMessage(messageId, "updated", otherUserId))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(messages);
    }

    @Test
    void deleteMessageAllowsMatchingUserId() {
        Message message = createMessage();
        when(messages.get(messageId)).thenReturn(message);

        application.deleteMessage(messageId, userId);

        verify(messages).delete(message);
    }

    @Test
    void deleteMessageDeniesMismatchedUserIdBeforeLookingUpMessage() {
        assertThatThrownBy(() -> application.deleteMessage(messageId, otherUserId))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(messages);
    }

    private User createAuthor() {
        User user = User.createUser("user", "user@example.com", "password", null);
        ReflectionTestUtils.setField(user, "id", userId);
        return user;
    }

    private Message createMessage() {
        return Message.of("original", createAuthor(), Channel.createPublicChannel("public", null), List.of());
    }
}
