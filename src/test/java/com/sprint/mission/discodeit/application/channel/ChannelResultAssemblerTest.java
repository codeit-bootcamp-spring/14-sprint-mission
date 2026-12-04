package com.sprint.mission.discodeit.application.channel;

import com.sprint.mission.discodeit.core.application.channel.port.in.dto.response.ChannelResult;
import com.sprint.mission.discodeit.core.application.channel.service.ChannelResultAssembler;
import com.sprint.mission.discodeit.core.application.message.port.out.MessagePort;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserResult;
import com.sprint.mission.discodeit.core.application.user.service.UserResultAssembler;
import com.sprint.mission.discodeit.core.domain.channel.Channel;
import com.sprint.mission.discodeit.core.domain.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChannelResultAssemblerTest {
    @Mock
    MessagePort messages;
    @Mock
    UserResultAssembler userResultAssembler;

    @InjectMocks
    ChannelResultAssembler assembler;

    @Test
    @DisplayName("빈 목록이 주어지면, 추가 조회 없이 빈 목록을 반환한다.")
    void givenEmptyChannels_whenToResults_thenReturnEmptyWithoutLookup() {
        List<ChannelResult> results = assembler.toResults(List.of());

        assertThat(results).isEmpty();
        verifyNoInteractions(messages, userResultAssembler);
    }

    @Test
    @DisplayName("여러 비공개 채널에 같은 참여자가 있으면, 참여자를 한 번만 조립해 채널별 순서대로 연결한다.")
    void givenPrivateChannelsSharingParticipant_whenToResults_thenAssembleParticipantsOnce() {
        // given
        User shared = createUser("shared");
        User first = createUser("first");
        User second = createUser("second");
        Channel firstChannel = createPrivateChannel(first, shared);
        Channel secondChannel = createPrivateChannel(shared, second);
        UserResult sharedResult = toUserResult(shared);
        UserResult firstResult = toUserResult(first);
        UserResult secondResult = toUserResult(second);
        when(messages.findLastMessageAtByChannelId(List.of(firstChannel.getId(), secondChannel.getId())))
                .thenReturn(Map.of());
        when(userResultAssembler.toResults(List.of(first, shared, second)))
                .thenReturn(List.of(firstResult, sharedResult, secondResult));

        // when
        List<ChannelResult> results = assembler.toResults(List.of(firstChannel, secondChannel));

        // then
        assertThat(results).extracting(ChannelResult::id)
                .containsExactly(firstChannel.getId(), secondChannel.getId());
        assertThat(results.get(0).participants()).containsExactly(firstResult, sharedResult);
        assertThat(results.get(1).participants()).containsExactly(sharedResult, secondResult);
        verify(userResultAssembler, times(1)).toResults(List.of(first, shared, second));
        verify(messages, times(1)).findLastMessageAtByChannelId(List.of(firstChannel.getId(), secondChannel.getId()));
    }

    @Test
    @DisplayName("공개 채널은 참여자를 null로 반환하고, 참여자를 조립하지 않는다.")
    void givenPublicChannel_whenToResults_thenReturnNullParticipants() {
        Channel publicChannel = createPublicChannel();
        when(messages.findLastMessageAtByChannelId(List.of(publicChannel.getId()))).thenReturn(Map.of());
        when(userResultAssembler.toResults(List.of())).thenReturn(List.of());

        List<ChannelResult> results = assembler.toResults(List.of(publicChannel));

        assertThat(results.getFirst().participants()).isNull();
        verify(userResultAssembler).toResults(List.of());
    }

    @Test
    @DisplayName("마지막 메시지 시각이 있으면 그 값을, 없으면 채널 수정 시각을 반환한다.")
    void givenLastMessageAt_whenToResults_thenUseItOrFallbackToUpdatedAt() {
        Channel withMessage = createPublicChannel();
        Channel withoutMessage = createPublicChannel();
        Instant lastMessageAt = Instant.parse("2026-01-01T00:00:00Z");
        when(messages.findLastMessageAtByChannelId(List.of(withMessage.getId(), withoutMessage.getId())))
                .thenReturn(Map.of(withMessage.getId(), lastMessageAt));
        when(userResultAssembler.toResults(List.of())).thenReturn(List.of());

        List<ChannelResult> results = assembler.toResults(List.of(withMessage, withoutMessage));

        assertThat(results.get(0).lastMessageAt()).isEqualTo(lastMessageAt);
        assertThat(results.get(1).lastMessageAt()).isEqualTo(withoutMessage.getUpdatedAt());
    }

    private Channel createPublicChannel() {
        Channel channel = Channel.createPublicChannel("public", null);
        ReflectionTestUtils.setField(channel, "id", UUID.randomUUID());
        return channel;
    }

    private Channel createPrivateChannel(User... participants) {
        List<User> users = List.of(participants);
        Channel channel = Channel.createPrivateChannel(users.stream().map(User::getId).toList());
        ReflectionTestUtils.setField(channel, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(channel, "participants", new ArrayList<>(users));
        return channel;
    }

    private User createUser(String username) {
        User user = User.createUser(username, username + "@example.com", "password", null);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }

    private UserResult toUserResult(User user) {
        return new UserResult(user.getId(), user.getUsername(), user.getEmail(), null, false, user.getRole().name());
    }
}
