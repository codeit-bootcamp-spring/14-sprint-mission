package com.sprint.mission.discodeit.notification.domain;

import com.sprint.mission.discodeit.readstatus.domain.ReadStatus;
import com.sprint.mission.discodeit.user.domain.User;
import java.util.List;
import java.util.UUID;

public final class NotificationRecipientPolicy {

  public List<User> selectRecipients(
      List<ReadStatus> readStatuses,
      UUID authorId
  ) {
    return readStatuses.stream()
        .filter(ReadStatus::isNotificationEnabled
        )
        .map(ReadStatus::getUser)
        .filter(user -> !user.getId().equals(authorId))
        .toList();
  }
}
