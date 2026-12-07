package com.sprint.mission.discodeit.notification.event;

import java.util.UUID;

public record MessageCreatedEvent(UUID channelId, String channelName, UUID authorId, String authorName,
                                  String content) {
}
