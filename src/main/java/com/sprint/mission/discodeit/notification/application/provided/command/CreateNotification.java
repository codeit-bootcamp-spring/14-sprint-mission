package com.sprint.mission.discodeit.notification.application.provided.command;

import com.sprint.mission.discodeit.user.domain.Role;
import java.util.UUID;

public sealed interface CreateNotification {

  record RoleChanged(
      UUID receiverId,
      Role previouesRole,
      Role newRole
  ) implements CreateNotification {

    public static RoleChanged to(UUID receiverId, Role previouesRole, Role newRole) {
      return new RoleChanged(receiverId, previouesRole, newRole);
    }
  }

  record MessageCreated(
      UUID channelId,
      UUID authorId,
      String authorName,
      String channelName,
      String content
  ) implements CreateNotification {

    public static MessageCreated to(UUID channelId, UUID authorId, String authorName,
        String channelName, String content) {
      return new MessageCreated(channelId, authorId, authorName, channelName, content);
    }
  }

}
