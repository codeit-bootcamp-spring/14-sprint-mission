package com.sprint.mission.discodeit.notification.application.mapper;

import com.sprint.mission.discodeit.notification.application.dto.NotificationDto;
import com.sprint.mission.discodeit.notification.domain.Notification;
import org.springframework.stereotype.Component;

@Component
public class NotificationMapper {

  public NotificationDto toDto(
      Notification notification
  ) {
    return NotificationDto.to(
        notification.getId(),
        notification.getCreatedAt(),
        notification.getUser().getId(),
        notification.getTitle(),
        notification.getContent()
    );
  }
}
