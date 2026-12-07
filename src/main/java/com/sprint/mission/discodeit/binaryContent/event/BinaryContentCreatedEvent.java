package com.sprint.mission.discodeit.binaryContent.event;

import java.util.UUID;

public record BinaryContentCreatedEvent(UUID binaryContentId, byte[] bytes) {
}
