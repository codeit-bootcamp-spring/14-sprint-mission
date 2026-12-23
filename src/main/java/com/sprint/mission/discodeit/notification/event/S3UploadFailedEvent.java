package com.sprint.mission.discodeit.notification.event;

import java.util.UUID;

public record S3UploadFailedEvent(UUID binaryContentId, String requestId, String errorMessage) {
}
