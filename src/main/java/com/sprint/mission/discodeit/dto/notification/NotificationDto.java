package com.sprint.mission.discodeit.dto.notification;

import com.sprint.mission.discodeit.entity.Notification;
import java.time.Instant;
import java.util.UUID;

public record NotificationDto(
    UUID id,
    Instant createdAt,
    UUID receiverId,
    String title,
    String content
) {
    public static NotificationDto from(Notification n) {
        return new NotificationDto(n.getId(), n.getCreatedAt(), n.getReceiverId(), n.getTitle(), n.getContent());
    }
}
