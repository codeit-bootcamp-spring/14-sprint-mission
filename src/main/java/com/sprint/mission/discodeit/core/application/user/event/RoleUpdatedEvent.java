package com.sprint.mission.discodeit.core.application.user.event;

import java.util.UUID;

public record RoleUpdatedEvent(UUID userId,
                               String oldRole,
                               String newRole) {
    public static RoleUpdatedEvent of(UUID userId,
                                      String oldRole,
                                      String newRole) {
        return new RoleUpdatedEvent(userId, oldRole, newRole);
    }
}
