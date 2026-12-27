package com.sprint.mission.discodeit.notification.application;

import com.sprint.mission.discodeit.common.exception.DiscodeitRuntimeException;
import com.sprint.mission.discodeit.common.exception.ErrorCode;
import com.sprint.mission.discodeit.notification.application.dto.NotificationDto;
import com.sprint.mission.discodeit.notification.application.mapper.NotificationMapper;
import com.sprint.mission.discodeit.notification.application.provided.query.NotificationEntityFinder;
import com.sprint.mission.discodeit.notification.application.provided.query.NotificationFinder;
import com.sprint.mission.discodeit.notification.application.required.NotificationRepository;
import com.sprint.mission.discodeit.notification.domain.Notification;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationQueryService implements NotificationFinder, NotificationEntityFinder {

  private final NotificationRepository notificationRepository;
  private final NotificationMapper notificationMapper;

  @Override
  public Notification getEntityById(UUID notificationId) {
    return notificationRepository.findById(notificationId)
        .orElseThrow(() ->
            new DiscodeitRuntimeException(ErrorCode.NOTIFICATION_NOT_FOUND));
  }

  @Override
  public List<NotificationDto> getAllByReceiverId(UUID receiverId) {
    return notificationRepository.findAllByReceiverId(receiverId)
        .stream()
        .map(notificationMapper::toDto)
        .toList();
  }
}
