package com.sprint.mission.discodeit.notification.service;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

import com.sprint.mission.discodeit.notification.domain.Notification;
import com.sprint.mission.discodeit.notification.event.MessageCreatedEvent;
import com.sprint.mission.discodeit.notification.event.RoleUpdatedEvent;
import com.sprint.mission.discodeit.notification.repository.NotificationRepository;
import com.sprint.mission.discodeit.readStatus.repository.ReadStatusRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class NotificationRequiredEventListener {

    private final ReadStatusRepository readStatusRepository;
    private final NotificationRepository notificationRepository;

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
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

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(RoleUpdatedEvent event) {
        notificationRepository.save(new Notification(
            event.userId(), "권한이 변경되었습니다.", event.oldRole() + " -> " + event.newRole()));
    }
}
