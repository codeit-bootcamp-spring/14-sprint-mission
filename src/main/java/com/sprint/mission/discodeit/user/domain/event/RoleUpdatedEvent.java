package com.sprint.mission.discodeit.user.domain.event;

import com.sprint.mission.discodeit.user.domain.entity.Role;
import java.util.UUID;

public record RoleUpdatedEvent(
    UUID userId,
    Role prevRole,
    Role postRole
) {
}
