package com.sprint.mission.discodeit.core.application.notification.port.in;

import java.util.List;
import java.util.UUID;

public interface NotificationUseCase {
    List<NotificationResult> getByUserId(UUID userId);

    void delete(UUID notificationId, UUID userId);

    List<NotificationResult> create(List<UUID> receiverIds, String title, String content);

    NotificationResult create(UUID receiverId, String title, String content);
}
