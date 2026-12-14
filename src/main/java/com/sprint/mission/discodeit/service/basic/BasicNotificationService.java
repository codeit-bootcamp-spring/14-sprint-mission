package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.data.NotificationDto;
import com.sprint.mission.discodeit.entity.Notification;
import com.sprint.mission.discodeit.exception.notification.NotificationForbiddenException;
import com.sprint.mission.discodeit.exception.notification.NotificationNotFoundException;
import com.sprint.mission.discodeit.mapper.NotificationMapper;
import com.sprint.mission.discodeit.repository.NotificationRepository;
import com.sprint.mission.discodeit.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicNotificationService implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;
    private final CacheManager cacheManager;

    @Cacheable(cacheNames = "notifications", key = "#receiverId")
    @Transactional(readOnly = true)
    @Override
    public List<NotificationDto> findAllByReceiverId(UUID receiverId) {
        log.debug("알림 목록 조회 시작: receiverId={}", receiverId);
        List<NotificationDto> notifications = notificationRepository
                .findAllByReceiverIdOrderByCreatedAtDesc(receiverId).stream()
                .map(notificationMapper::toDto)
                .toList();
        log.info("알림 목록 조회 완료: receiverId={}, count={}", receiverId, notifications.size());
        return notifications;
    }
    @CacheEvict(cacheNames = "notifications", key = "#receiverId")
    @Transactional
    @Override
    public void delete(UUID notificationId, UUID receiverId) {
        log.debug("알림 삭제 시작: id={}, receiverId={}", notificationId, receiverId);
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> NotificationNotFoundException.withId(notificationId));

        // 요청자 본인의 알림만 삭제할 수 있다. (403)
        if (!notification.getReceiverId().equals(receiverId)) {
            throw NotificationForbiddenException.of(notificationId, receiverId);
        }

        notificationRepository.delete(notification);
        log.info("알림 삭제 완료: id={}", notificationId);
    }

    // AFTER_COMMIT 리스너에서 호출되므로 새 트랜잭션에서 저장해야 DB에 반영된다.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Override
    public void create(List<UUID> receiverIds, String title, String content) {
        if (receiverIds.isEmpty()) {
            return;
        }
        List<Notification> notifications = receiverIds.stream()
                .map(receiverId -> new Notification(receiverId, title, content))
                .toList();
        notificationRepository.saveAll(notifications);

        // 받는 사람마다 알림 목록 캐시를 비운다
        Cache cache = cacheManager.getCache("notifications");
        if (cache != null) {
            receiverIds.forEach(cache::evict);
        }
        log.info("알림 생성 완료: count={}, title={}", notifications.size(), title);
    }
}
