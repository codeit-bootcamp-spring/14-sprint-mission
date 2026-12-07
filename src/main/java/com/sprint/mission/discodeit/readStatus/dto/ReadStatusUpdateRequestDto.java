package com.sprint.mission.discodeit.readStatus.dto;

import java.time.Instant;

public record ReadStatusUpdateRequestDto(
    Instant newLastReadAt,
    Boolean newNotificationEnabled
) {
}
