package com.sprint.mission.discodeit.notification.application;

import com.sprint.mission.discodeit.user.domain.entity.Role;
import java.util.UUID;

public interface NotificationUseCase {
  void createForMessage(UUID messageId);
  void createForUserRole(UUID userId, Role prevRole, Role postRole);
  void createForBinaryContentUploadFail(String requestId, UUID binaryContentId, String errorMessage);
}
