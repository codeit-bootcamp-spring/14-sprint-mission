package com.sprint.mission.discodeit.adapter.in.web.controller.readStatus.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.annotation.Nullable;

import java.time.Instant;

public record ReadStatusUpdateDto(@Nullable Instant newLastReadAt,
                                  @Nullable @JsonAlias("notificationEnabled") Boolean newNotificationEnabled) {
}
