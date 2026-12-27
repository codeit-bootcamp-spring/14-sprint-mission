package com.sprint.mission.discodeit.event.listener;

import com.sprint.mission.discodeit.dto.notification.NotificationDto;
import com.sprint.mission.discodeit.entity.Notification;
import com.sprint.mission.discodeit.event.MessageCreatedEvent;
import com.sprint.mission.discodeit.event.RoleUpdatedEvent;
import com.sprint.mission.discodeit.event.SseEvent;
import com.sprint.mission.discodeit.repository.NotificationRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationRequiredEventListener {

    private final ReadStatusRepository readStatusRepository;
    private final NotificationRepository notificationRepository;
    private final CacheManager cacheManager;
    private final ApplicationEventPublisher eventPublisher;

    @Async
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(MessageCreatedEvent event) {
        String title = event.channelName() == null
            ? event.authorName()
            : event.authorName() + " (#" + event.channelName() + ")";
        String content = event.content() == null ? "" : event.content();   // 첨부파일만 보낸 경우

        List<Notification> notifications = readStatusRepository
            .findAllByChannel_IdAndNotificationEnabledTrue(event.channelId()).stream()
            .map(rs -> rs.getUser().getId())
            .filter(userId -> !userId.equals(event.authorId()))   // 보낸 사람 제외
            .map(userId -> new Notification(userId, title, content))
            .toList();

        notificationRepository.saveAll(notifications);
        notifications.forEach(n -> eventPublisher.publishEvent(SseEvent.to(
            List.of(n.getReceiverId()), "notifications.created", NotificationDto.from(n))));

        // 알림 받은 사람들 캐시만 무효화 (여러 명)
        Cache cache = cacheManager.getCache("userNotifications");
        if (cache != null) {
            notifications.forEach(n -> cache.evict(n.getReceiverId()));
        }
    }

    @Async
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(RoleUpdatedEvent event) {
        Notification notification = notificationRepository.save(new Notification(
            event.userId(),
            "권한이 변경되었습니다.",
            event.oldRole() + " -> " + event.newRole()));
        eventPublisher.publishEvent(SseEvent.to(
            List.of(notification.getReceiverId()), "notifications.created", NotificationDto.from(notification)));

        // 권한 바뀐 당사자 캐시만 무효화 (한 명)
        Cache cache = cacheManager.getCache("userNotifications");
        if (cache != null) {
            cache.evict(event.userId());
        }
    }
}