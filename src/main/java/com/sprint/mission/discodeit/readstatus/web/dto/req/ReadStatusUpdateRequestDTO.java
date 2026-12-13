package com.sprint.mission.discodeit.readstatus.web.dto.req;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record ReadStatusUpdateRequestDTO(
    @NotNull
    Instant newLastReadAt,

    @NotNull
    Boolean newNotificationEnabled
) {}
