package com.sprint.mission.discodeit.core.domain.message;

import java.util.List;
import java.util.UUID;

public record MessageCreatedEvent(List<UUID> receiverIds,
                                  String senderName,
                                  String channelName,
                                  String content) {
    public static MessageCreatedEvent of(List<UUID> receiverIds,
                                         String senderName,
                                         String channelName,
                                         String content) {
        return new MessageCreatedEvent(
                receiverIds,
                senderName,
                channelName,
                content
        );
    }
}
