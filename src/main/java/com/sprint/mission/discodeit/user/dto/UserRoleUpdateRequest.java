package com.sprint.mission.discodeit.user.dto;

import java.util.UUID;

import com.sprint.mission.discodeit.user.domain.Role;

public record UserRoleUpdateRequest(
    UUID userId,
    Role newRole
) {
}
