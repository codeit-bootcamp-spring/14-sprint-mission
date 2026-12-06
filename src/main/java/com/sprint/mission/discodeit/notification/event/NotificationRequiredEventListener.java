package com.sprint.mission.discodeit.notification.event;

import java.util.List;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

import com.sprint.mission.discodeit.notification.domain.Notification;
import com.sprint.mission.discodeit.notification.repository.NotificationRepository;
import com.sprint.mission.discodeit.readStatus.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.user.domain.Role;
import com.sprint.mission.discodeit.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class NotificationRequiredEventListener {

    private final ReadStatusRepository readStatusRepository;
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    @Async
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @CacheEvict(value = "notifications", allEntries = true)
    public void on(MessageCreatedEvent event) {
        String title = event.authorName() + " (#" + event.channelName() + ")";

        List<Notification> notifications = readStatusRepository
            .findAllByChannelIdAndNotificationEnabledTrue(event.channelId()).stream()
            .map(readStatus -> readStatus.getUser().getId())
            .filter(userId -> !userId.equals(event.authorId()))        // 보낸 사람은 제외
            .map(userId -> new Notification(userId, title, event.content()))
            .toList();

        notificationRepository.saveAll(notifications);
    }

    @Async
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @CacheEvict(value = "notifications", allEntries = true)
    public void on(RoleUpdatedEvent event) {
        notificationRepository.save(new Notification(
            event.userId(), "권한이 변경되었습니다.", event.oldRole() + " -> " + event.newRole()));
    }

    @Async
    @EventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @CacheEvict(value = "notifications", allEntries = true)
    public void on(S3UploadFailedEvent event) {
        String content = "RequestId: " + event.requestId() + "\n"
            + "BinaryContentId: " + event.binaryContentId() + "\n"
            + "Error: " + event.errorMessage();

        List<Notification> notifications = userRepository.findAllByRole(Role.ADMIN).stream()
            .map(admin -> new Notification(admin.getId(), "S3 파일 업로드 실패", content))
            .toList();

        notificationRepository.saveAll(notifications);
    }
}
