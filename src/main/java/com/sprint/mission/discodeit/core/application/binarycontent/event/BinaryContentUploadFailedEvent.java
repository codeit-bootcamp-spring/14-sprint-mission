package com.sprint.mission.discodeit.core.application.binarycontent.event;

import org.jspecify.annotations.Nullable;

import java.util.UUID;

public record BinaryContentUploadFailedEvent(@Nullable UUID requestId,
                                             UUID binaryContentId,
                                             String message) {
    public static BinaryContentUploadFailedEvent of(@Nullable UUID requestId,
                                                   UUID binaryContentId,
                                                   String message) {
        return new BinaryContentUploadFailedEvent(requestId, binaryContentId, message);
    }
}
