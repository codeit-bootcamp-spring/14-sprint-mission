package com.sprint.mission.discodeit.core.application.notification.service;

import com.sprint.mission.discodeit.core.application.notification.port.in.NotificationResult;
import com.sprint.mission.discodeit.core.application.notification.port.in.NotificationUseCase;
import com.sprint.mission.discodeit.core.application.notification.port.out.NotificationPort;
import com.sprint.mission.discodeit.core.common.annotation.ApplicationService;
import com.sprint.mission.discodeit.core.domain.Notification;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@ApplicationService
@RequiredArgsConstructor
public class NotificationApplication implements NotificationUseCase {

    private final NotificationPort notifications;

    @Transactional
    @Override
    public List<NotificationResult> getByUserId(UUID userId) {
        return notifications.findAllByReceiverId(userId).stream()
                .map(NotificationResult::from)
                .toList();
    }

    @PreAuthorize("principal.userId == #userId")
    @Transactional
    @Override
    public void delete(UUID notificationId, UUID userId) {
        Notification deleting = notifications.get(notificationId);
        notifications.delete(deleting);
    }

    @Transactional
    @Override
    public List<NotificationResult> create(List<UUID> receiverIds, String title, String content) {
        return createNotifications(receiverIds, title, content);
    }

    @Transactional
    @Override
    public NotificationResult create(UUID receiverId, String title, String content) {
        return createNotifications(List.of(receiverId), title, content).getFirst();
    }

    private List<NotificationResult> createNotifications(List<UUID> receiverIds, String title, String content) {
        List<Notification> created = receiverIds.stream()
                .map(receiverId -> Notification.create(receiverId, title, content))
                .toList();
        return notifications.saveAll(created).stream()
                .map(NotificationResult::from)
                .toList();
    }
}
