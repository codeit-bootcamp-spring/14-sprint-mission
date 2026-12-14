package com.sprint.mission.discodeit.notification.application.provided.query;

import com.sprint.mission.discodeit.notification.domain.Notification;
import java.util.UUID;

public interface NotificationEntityFinder {

  Notification getEntityById(UUID notificationId);

}
