package com.sprint.mission.discodeit.core.application.channel.service;

import com.sprint.mission.discodeit.core.application.channel.port.in.dto.response.ChannelResult;
import com.sprint.mission.discodeit.core.application.message.port.out.MessagePort;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserResult;
import com.sprint.mission.discodeit.core.application.user.service.UserResultAssembler;
import com.sprint.mission.discodeit.core.common.assembler.ResultAssembler;
import com.sprint.mission.discodeit.core.domain.channel.Channel;
import com.sprint.mission.discodeit.core.domain.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ChannelResultAssembler implements ResultAssembler<Channel, ChannelResult> {
    private final MessagePort messages;
    private final UserResultAssembler userResultAssembler;

    @Override
    public List<ChannelResult> toResults(List<Channel> channels) {
        if (channels.isEmpty()) {
            return List.of();
        }

        List<UUID> channelIds = channels.stream()
                .map(Channel::getId)
                .toList();
        Map<UUID, Instant> lastMessageAtByChannelId = messages.findLastMessageAtByChannelId(channelIds);
        Map<UUID, List<UserResult>> participantsByChannelId = assembleParticipants(channels);

        return channels.stream()
                .map(channel -> ChannelResult.from(
                        channel,
                        participantsByChannelId.get(channel.getId()),
                        lastMessageAtByChannelId.getOrDefault(channel.getId(), channel.getUpdatedAt())
                ))
                .toList();
    }

    private Map<UUID, List<UserResult>> assembleParticipants(List<Channel> channels) {
        List<Channel> privateChannels = channels.stream()
                .filter(Channel::isPrivate)
                .toList();
        List<User> participants = privateChannels.stream()
                .flatMap(channel -> channel.getParticipants().stream())
                .distinct()
                .toList();
        Map<UUID, UserResult> userResultsById = userResultAssembler.toResults(participants).stream()
                .collect(Collectors.toMap(
                        UserResult::id,
                        Function.identity(),
                        (existing, duplicated) -> existing)
                );

        return privateChannels.stream()
                .collect(Collectors.toMap(
                        Channel::getId,
                        channel -> channel.getParticipants().stream()
                                .map(user -> userResultsById.get(user.getId()))
                                .toList()
                ));
    }
}
