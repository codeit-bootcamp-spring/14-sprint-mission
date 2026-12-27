package com.sprint.mission.discodeit.user.application.dto;

import com.sprint.mission.discodeit.user.domain.Role;
import java.util.UUID;

public record RoleUpdatedEvent(
    UUID userId,
    Role previousrole,
    Role newRole
) {

  public static RoleUpdatedEvent to(UUID userId,
      Role previousrole,
      Role newRole) {
    return new RoleUpdatedEvent(userId, previousrole, newRole);
  }
}
