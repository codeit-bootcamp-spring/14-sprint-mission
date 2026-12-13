package com.sprint.mission.discodeit.binarycontent.application;

import java.util.UUID;

public record BinaryContentCreatedEvent(
    UUID binaryContentId,
    byte[] bytes
) {
}
