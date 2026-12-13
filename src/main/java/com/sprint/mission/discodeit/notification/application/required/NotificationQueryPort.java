package com.sprint.mission.discodeit.notification.application.required;

import com.sprint.mission.discodeit.notification.domain.Notification;
import java.util.List;
import java.util.UUID;

public interface NotificationQueryPort {
  List<Notification> findAllByReceiverId(UUID receiverId);
}
