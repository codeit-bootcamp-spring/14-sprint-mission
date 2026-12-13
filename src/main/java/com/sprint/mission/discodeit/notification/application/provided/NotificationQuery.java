package com.sprint.mission.discodeit.notification.application.provided;

import com.sprint.mission.discodeit.notification.adapter.web.dto.NotificationResponse;
import com.sprint.mission.discodeit.notification.domain.Notification;
import java.util.List;
import java.util.UUID;

public interface NotificationQuery {
  List<NotificationResponse> findAllByReceiverId(UUID receiverId);
}
