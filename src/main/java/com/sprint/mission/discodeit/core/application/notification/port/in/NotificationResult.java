package com.sprint.mission.discodeit.core.application.notification.port.in;

import com.sprint.mission.discodeit.core.domain.Notification;

import java.time.Instant;
import java.util.UUID;

public record NotificationResult(UUID id,
                                 Instant createdAt,
                                 UUID receiverId,
                                 String title,
                                 String content) {
    public static NotificationResult from(Notification notification) {
        return new NotificationResult(
                notification.getId(),
                notification.getCreatedAt(),
                notification.getReceiverId(),
                notification.getTitle(),
                notification.getContent()
        );
    }
}
