package com.sprint.mission.discodeit.notification.application.service;

import com.sprint.mission.discodeit.notification.api.NotificationCreatedEvent;
import com.sprint.mission.discodeit.notification.application.mapper.NotificationMapper;
import com.sprint.mission.discodeit.notification.domain.Notification;
import com.sprint.mission.discodeit.notification.domain.NotificationRepository;
import com.sprint.mission.discodeit.notification.domain.exception.NotificationNotFoundException;
import com.sprint.mission.discodeit.notification.web.dto.NotificationDto;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicNotificationService implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Cacheable(cacheNames = "notifications", key = "#receiverId")
    public List<NotificationDto> findAllByReceiverId(UUID receiverId) {
        List<Notification> results = notificationRepository.findAllByReceiverId(receiverId);
        return results.stream()
            .map(noti -> notificationMapper.toDto(noti))
            .toList();
    }

    @Override
    @CacheEvict(cacheNames = "notifications", allEntries = true)
    /* TODO: 이렇게 db를 조회하는 SpEL이라면 @Preauthorized를 하는게 맞는지,
     *   아니면 서비스로직 내부로 검증코드를 넣는게 맞는지
     *   문제점: 서비스코드 내의 검사를 위해 똑같은 검증을 preAuthorized에서 미리함 */
    @PreAuthorize("!@notificationRepository.existsById(#notificationId) or "
        + "@notificationRepository.existsByIdAndReceiverId(#notificationId, principal.userDto.id())")
    @Transactional
    public void delete(UUID notificationId) {
        if (!notificationRepository.existsById(notificationId)) {
            throw new NotificationNotFoundException(notificationId);
        }
        notificationRepository.deleteById(notificationId);
    }

    @Override
    @CacheEvict(cacheNames = "notifications", key = "#receiverId")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public NotificationDto create(UUID receiverId, String title, String content) {
        Notification notification = new Notification(receiverId, title, content);
        notificationRepository.save(notification);
        NotificationDto notificationDto = notificationMapper.toDto(notification);
        eventPublisher.publishEvent(new NotificationCreatedEvent(notificationDto));
        return notificationDto;
    }
}
