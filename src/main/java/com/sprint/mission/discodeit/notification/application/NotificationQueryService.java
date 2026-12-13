package com.sprint.mission.discodeit.notification.application;

import com.sprint.mission.discodeit.notification.adapter.web.dto.NotificationResponse;
import com.sprint.mission.discodeit.notification.application.provided.NotificationQuery;
import com.sprint.mission.discodeit.notification.application.required.NotificationQueryPort;
import com.sprint.mission.discodeit.notification.domain.Notification;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationQueryService implements NotificationQuery {
  private final NotificationQueryPort notificationQueryPort;

  @Cacheable(cacheNames = "notificationByUserId", key = "#receiverId")
  @Transactional(readOnly = true)
  @Override
  public List<NotificationResponse> findAllByReceiverId(UUID receiverId) {
    List<Notification> allByReceiverId = notificationQueryPort.findAllByReceiverId(receiverId);
    return allByReceiverId.stream()
        .map(NotificationResponse::from)
        .toList();
  }
}
