package com.sprint.mission.discodeit.notification.adapter.web.dto;

import com.sprint.mission.discodeit.notification.domain.Notification;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
    UUID id,
    Instant createdAt,
    UUID receiverId,
    String title,
    String content
) {
  public static NotificationResponse from(Notification notification) {
    return new NotificationResponse(
      notification.getId(),
      notification.getCreatedAt(),
      notification.getReceiverId(),
      notification.getTitle(),
      notification.getContent()
    );
  }
}
