package com.sprint.mission.discodeit.event.listener;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.data.NotificationDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Role;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.event.message.ChannelCreatedEvent;
import com.sprint.mission.discodeit.event.message.NotificationCreatedEvent;
import com.sprint.mission.discodeit.event.message.UserLogInOutEvent;
import com.sprint.mission.discodeit.service.SseService;
import com.sprint.mission.discodeit.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class SseRequiredEventListenerTest {

    @Mock
    private SseService sseService;

    @Mock
    private UserService userService;

    @InjectMocks
    private SseRequiredEventListener listener;

    @Test
    @DisplayName("알림 생성 이벤트는 알림 받는 사람에게만 보낸다")
    void notificationCreated_SendsToReceiver() {
        UUID receiverId = UUID.randomUUID();
        NotificationDto notification = new NotificationDto(UUID.randomUUID(), Instant.now(), receiverId, "제목", "내용");
        listener.on(new NotificationCreatedEvent(notification, Instant.now()));

        verify(sseService).send(Set.of(receiverId), "notifications.created", notification);
    }

    @Test
    @DisplayName("공개 채널 생성 이벤트는 모두에게 보낸다")
    void publicChannelCreated_Broadcasts() {
        ChannelDto channel = new ChannelDto(UUID.randomUUID(), ChannelType.PUBLIC, "공지", "설명", List.of(), null);
        listener.on(new ChannelCreatedEvent(channel, Instant.now()));

        verify(sseService).broadcast("channels.created", channel);
    }

    @Test
    @DisplayName("비공개 채널 생성 이벤트는 참여자에게만 보낸다")
    void privateChannelCreated_SendsToParticipants() {
        UserDto alice = userDto("alice");
        UserDto bob = userDto("bob");
        ChannelDto channel = new ChannelDto(UUID.randomUUID(), ChannelType.PRIVATE, null, null, List.of(alice, bob), null);
        listener.on(new ChannelCreatedEvent(channel, Instant.now()));
        verify(sseService).send(List.of(alice.id(), bob.id()), "channels.created", channel);
    }

    @Test
    @DisplayName("로그인 이벤트는 최신 사용자 정보를 users.updated로 모두에게 보낸다")
    void userLoggedIn_BroadcastUpdatedUser() {
        UserDto alice = userDto("alice");
        given(userService.find(alice.id())).willReturn(alice);
        listener.on(new UserLogInOutEvent(alice.id(), true));
        verify(sseService).broadcast("users.updated", alice);
    }

    private UserDto userDto(String username) {
        return new UserDto(UUID.randomUUID(), username, username + "@test.com", null, true, Role.USER);
    }
}
