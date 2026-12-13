package com.sprint.mission.discodeit.user.domain.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RoleChangeRepository {
  void markChanged(UUID userId, Instant changeAt);
  Optional<Instant> findChangeAt(UUID userId);
}
