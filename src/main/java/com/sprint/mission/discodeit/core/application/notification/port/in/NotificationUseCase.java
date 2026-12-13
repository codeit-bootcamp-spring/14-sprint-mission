package com.sprint.mission.discodeit.core.application.notification.port.in;

import java.util.List;
import java.util.UUID;

public interface NotificationUseCase {
    List<NotificationResult> getByUserId(UUID userId);

    void delete(UUID notificationId, UUID userId);

    List<NotificationResult> createMessageNotifications(List<UUID> receiverIds, UUID channelId, String title, String content);

    NotificationResult createRoleChangeNotification(UUID receiverId, String title, String content);

    List<NotificationResult> createUploadFailedNotificationForAdmin(String title, String content);
}
