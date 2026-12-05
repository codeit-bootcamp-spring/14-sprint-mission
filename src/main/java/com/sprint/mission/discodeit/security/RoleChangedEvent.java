package com.sprint.mission.discodeit.security;

import com.sprint.mission.discodeit.entity.Role;

import java.util.UUID;

/**
 * @param oldRole 변경 전 권한
 * @param userId 권한이 바뀐 사용자
 * @Param newRole 변경 후 권한
 * @Param requesterId 변경을 요청한 관리자
 */
public record RoleChangedEvent(UUID userId, Role oldRole, Role newRole, UUID requesterId) {
}
