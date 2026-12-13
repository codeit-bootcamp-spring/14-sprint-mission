package com.sprint.mission.discodeit.binarycontent.application;

import java.util.UUID;

public record BinaryContentUploadFailedEvent(
    String requestId,
    UUID binaryContentId,
    String errorMessage
) {
}
