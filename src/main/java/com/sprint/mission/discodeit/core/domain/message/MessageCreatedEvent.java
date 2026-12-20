package com.sprint.mission.discodeit.core.domain.message;

import com.sprint.mission.discodeit.core.application.message.port.in.dto.response.MessageResult;

import java.util.List;
import java.util.UUID;

public record MessageCreatedEvent(List<UUID> receiverIds,
                                  String channelName,
                                  MessageResult message) {
    public static MessageCreatedEvent of(List<UUID> receiverIds,
                                         String channelName,
                                         MessageResult message) {
        return new MessageCreatedEvent(
                receiverIds,
                channelName,
                message
        );
    }

    public UUID channelId() {
        return message.channelId();
    }

    public String authorName() {
        return message().authorName();
    }

    public String content() {
        return message.content();
    }
}
