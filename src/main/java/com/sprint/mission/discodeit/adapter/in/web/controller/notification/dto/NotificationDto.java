package com.sprint.mission.discodeit.adapter.in.web.controller.notification.dto;

import com.sprint.mission.discodeit.core.application.notification.port.in.NotificationResult;

import java.time.Instant;
import java.util.UUID;

public record NotificationDto(UUID id,
                              Instant createdAt,
                              UUID receiverId,
                              String title,
                              String content) {
    public static NotificationDto from(NotificationResult result) {
        return new NotificationDto(
                result.id(),
                result.createdAt(),
                result.receiverId(),
                result.title(),
                result.content()
        );
    }
}
