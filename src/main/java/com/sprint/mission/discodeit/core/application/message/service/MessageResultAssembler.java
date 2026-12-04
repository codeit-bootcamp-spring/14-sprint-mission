package com.sprint.mission.discodeit.core.application.message.service;

import com.sprint.mission.discodeit.core.application.message.port.in.dto.response.MessageResult;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserResult;
import com.sprint.mission.discodeit.core.application.user.service.UserResultAssembler;
import com.sprint.mission.discodeit.core.common.assembler.ResultAssembler;
import com.sprint.mission.discodeit.core.domain.message.Message;
import com.sprint.mission.discodeit.core.domain.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class MessageResultAssembler implements ResultAssembler<Message, MessageResult> {
    private final UserResultAssembler userResultAssembler;

    @Override
    public List<MessageResult> toResults(List<Message> messages) {
        if (messages.isEmpty()) {
            return List.of();
        }

        Map<UUID, UserResult> authorsById = assembleAuthors(messages);
        return messages.stream()
                .map(message -> {
                    User author = message.getAuthor();
                    UserResult authorResult = Objects.nonNull(author)
                            ? authorsById.get(author.getId())
                            : null;
                    return MessageResult.from(message, authorResult);
                })
                .toList();
    }

    private Map<UUID, UserResult> assembleAuthors(List<Message> messages) {
        List<User> authors = messages.stream()
                .map(Message::getAuthor)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        return userResultAssembler.toResults(authors).stream()
                .collect(Collectors.toMap(UserResult::id, Function.identity()));
    }
}
