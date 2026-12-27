package com.sprint.mission.discodeit.notification.application.provided.command;

import java.util.UUID;

public interface NotificationRemover {

  void remove(UUID notificationId, UUID requestId);
}
