package com.sprint.mission.discodeit.core.application.notification.service;

import com.sprint.mission.discodeit.core.application.notification.port.in.NotificationResult;
import com.sprint.mission.discodeit.core.application.notification.port.in.NotificationUseCase;
import com.sprint.mission.discodeit.core.application.notification.port.out.NotificationPort;
import com.sprint.mission.discodeit.core.application.readstatus.port.out.ReadStatusPort;
import com.sprint.mission.discodeit.core.application.user.port.out.UserPort;
import com.sprint.mission.discodeit.core.common.annotation.ApplicationService;
import com.sprint.mission.discodeit.core.domain.Notification;
import com.sprint.mission.discodeit.core.domain.readstatus.ReadStatus;
import com.sprint.mission.discodeit.core.domain.user.Role;
import com.sprint.mission.discodeit.core.domain.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@ApplicationService
@RequiredArgsConstructor
public class NotificationApplication implements NotificationUseCase {

    private final NotificationPort notifications;
    private final ReadStatusPort readStatuses;
    private final UserPort users;

    @Transactional
    @Cacheable(value = "notifications", key = "#userId")
    @Override
    public List<NotificationResult> getByUserId(UUID userId) {
        return notifications.findAllByReceiverId(userId).stream()
                .map(NotificationResult::from)
                .toList();
    }

    @PreAuthorize("principal.userId == #userId")
    @Transactional
    @CacheEvict(value = "notifications", key = "#userId")
    @Override
    public void delete(UUID notificationId, UUID userId) {
        Notification deleting = notifications.get(notificationId);
        notifications.delete(deleting);
    }

    @Transactional
    @Override
    @CacheEvict(value = "notifications", allEntries = true, condition = "!#result.isEmpty()")
    public List<NotificationResult> createMessageNotifications(
            List<UUID> receiverIds, UUID channelId, String title, String content
    ) {
        Set<UUID> enabledReceiverIds = readStatuses.findAllByChannelId(channelId).stream()
                .filter(ReadStatus::isNotificationEnabled)
                .map(ReadStatus::getUserId)
                .collect(Collectors.toSet());

        List<Notification> created = receiverIds.stream()
                .filter(enabledReceiverIds::contains)
                .map(receiverId -> Notification.create(receiverId, title, content))
                .toList();
        return notifications.saveAll(created).stream()
                .map(NotificationResult::from)
                .toList();
    }

    @Transactional
    @Override
    @CacheEvict(value = "notifications", key = "#receiverId")
    public NotificationResult createRoleChangeNotification(UUID receiverId, String title, String content) {
        Notification created = Notification.create(receiverId, title, content);
        return NotificationResult.from(notifications.save(created));
    }

    @Override
    @CacheEvict(value = "notifications", allEntries = true, condition = "!#result.isEmpty()")
    public List<NotificationResult> createUploadFailedNotificationForAdmin(String title, String content) {
        List<User> admins = users.findAllByRole(Role.ADMIN);
        List<Notification> created = admins.stream()
                .map(admin -> Notification.create(admin.getId(), title, content))
                .toList();
        return notifications.saveAll(created).stream()
                .map(NotificationResult::from)
                .toList();
    }
}
