package com.sprint.mission.discodeit.core.domain.message;

import java.util.List;
import java.util.UUID;

public record MessageCreatedEvent(List<UUID> receiverIds,
                                  UUID channelId,
                                  String senderName,
                                  String channelName,
                                  String content) {
    public static MessageCreatedEvent of(List<UUID> receiverIds,
                                         UUID channelId,
                                         String senderName,
                                         String channelName,
                                         String content) {
        return new MessageCreatedEvent(
                receiverIds,
                channelId,
                senderName,
                channelName,
                content
        );
    }
}
