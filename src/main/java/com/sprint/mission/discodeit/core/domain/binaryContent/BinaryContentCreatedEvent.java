package com.sprint.mission.discodeit.core.domain.binaryContent;

import java.util.UUID;

public record BinaryContentCreatedEvent(UUID binaryContentId,
                                        byte[] content) {
    public static BinaryContentCreatedEvent of(UUID binaryContentId, byte[] content) {
        return new BinaryContentCreatedEvent(binaryContentId, content);
    }
}
