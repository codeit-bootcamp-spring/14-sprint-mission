package com.sprint.mission.discodeit.readstatus.application.dto;

import java.time.Instant;
import java.util.UUID;

public record ReadStatusDto(
    UUID id,
    UUID userId,
    UUID channelId,
    Instant lastReadAt,
    boolean notificationEnabled
) {

}
