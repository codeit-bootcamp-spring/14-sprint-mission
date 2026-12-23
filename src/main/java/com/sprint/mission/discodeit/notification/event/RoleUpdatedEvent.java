package com.sprint.mission.discodeit.notification.event;

import java.util.UUID;

import com.sprint.mission.discodeit.user.domain.Role;

public record RoleUpdatedEvent(UUID userId, Role oldRole, Role newRole) {
}
