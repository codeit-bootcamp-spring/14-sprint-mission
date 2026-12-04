package com.sprint.mission.discodeit.application.message;

import com.sprint.mission.discodeit.core.application.message.port.in.dto.response.MessageResult;
import com.sprint.mission.discodeit.core.application.message.service.MessageResultAssembler;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserResult;
import com.sprint.mission.discodeit.core.application.user.service.UserResultAssembler;
import com.sprint.mission.discodeit.core.domain.channel.Channel;
import com.sprint.mission.discodeit.core.domain.message.Message;
import com.sprint.mission.discodeit.core.domain.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MessageResultAssemblerTest {
    @Mock
    UserResultAssembler userResultAssembler;

    @InjectMocks
    MessageResultAssembler assembler;

    private final Channel channel = createChannel();

    @Test
    @DisplayName("빈 목록이 주어지면, 작성자 조립 없이 빈 목록을 반환한다.")
    void givenEmptyMessages_whenToResults_thenReturnEmptyWithoutAssemblingAuthors() {
        List<MessageResult> results = assembler.toResults(List.of());

        assertThat(results).isEmpty();
        verifyNoInteractions(userResultAssembler);
    }

    @Test
    @DisplayName("같은 작성자의 메시지가 여러 개면, 작성자를 한 번만 조립해 입력 순서대로 연결한다.")
    void givenMessagesBySameAuthor_whenToResults_thenAssembleAuthorsOnceInInputOrder() {
        // given
        User author = createUser("author");
        User other = createUser("other");
        Message first = createMessage("first", author);
        Message second = createMessage("second", other);
        Message third = createMessage("third", author);
        UserResult authorResult = toUserResult(author);
        UserResult otherResult = toUserResult(other);
        when(userResultAssembler.toResults(List.of(author, other)))
                .thenReturn(List.of(authorResult, otherResult));

        // when
        List<MessageResult> results = assembler.toResults(List.of(first, second, third));

        // then
        assertThat(results).extracting(MessageResult::content)
                .containsExactly("first", "second", "third");
        assertThat(results).extracting(MessageResult::author)
                .containsExactly(authorResult, otherResult, authorResult);
        verify(userResultAssembler, times(1)).toResults(List.of(author, other));
        verifyNoMoreInteractions(userResultAssembler);
    }

    @Test
    @DisplayName("작성자가 없는 메시지는 작성자를 null로 반환한다.")
    void givenMessageWithoutAuthor_whenToResults_thenReturnNullAuthor() {
        User author = createUser("author");
        Message withAuthor = createMessage("withAuthor", author);
        Message withoutAuthor = createMessage("withoutAuthor", null);
        UserResult authorResult = toUserResult(author);
        when(userResultAssembler.toResults(List.of(author))).thenReturn(List.of(authorResult));

        List<MessageResult> results = assembler.toResults(List.of(withAuthor, withoutAuthor));

        assertThat(results.get(0).author()).isEqualTo(authorResult);
        assertThat(results.get(1).author()).isNull();
    }

    private Channel createChannel() {
        Channel channel = Channel.createPublicChannel("public", null);
        ReflectionTestUtils.setField(channel, "id", UUID.randomUUID());
        return channel;
    }

    private User createUser(String username) {
        User user = User.createUser(username, username + "@example.com", "password", null);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }

    private Message createMessage(String content, User author) {
        Message message = Message.of(content, author, channel, null);
        ReflectionTestUtils.setField(message, "id", UUID.randomUUID());
        return message;
    }

    private UserResult toUserResult(User user) {
        return new UserResult(user.getId(), user.getUsername(), user.getEmail(), null, false, user.getRole().name());
    }
}
