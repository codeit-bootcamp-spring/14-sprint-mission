package com.sprint.mission.discodeit.notification.application.provided.command;

import com.sprint.mission.discodeit.user.domain.Role;
import com.sprint.mission.discodeit.user.domain.User;
import java.util.List;
import java.util.UUID;

public interface NotificationCommand {

  void registerRoleChanged(User receiver, Role previousRole, Role newRole);

  void registerMessageCreated(
      List<User> receivers,
      String authorName,
      String channelName,
      String content
  );

  void delete(UUID notificationId);

  void deleteAllByReceiverId(UUID receiverId);

}
