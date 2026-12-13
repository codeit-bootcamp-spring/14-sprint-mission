package com.sprint.mission.discodeit.message.domain.event;

import java.util.UUID;

public record MessageCreatedEvent(
    UUID messageId
) {
}
