package com.sprint.mission.discodeit.notification.application.dto;

import java.time.Instant;
import java.util.UUID;

public record NotificationDto(
    UUID notificationId,
    Instant createdAt,
    UUID receiverId,
    String title,
    String content
) {

  public static NotificationDto to(
      UUID notificationId,
      Instant createdAt,
      UUID receiverId,
      String title,
      String content
  ) {
    return new NotificationDto(notificationId, createdAt, receiverId, title, content);
  }
}
