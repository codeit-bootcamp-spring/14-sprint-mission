package com.sprint.mission.discodeit.notification.service;

import java.util.List;
import java.util.UUID;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sprint.mission.discodeit.common.exception.NotificationNotFoundException;
import com.sprint.mission.discodeit.notification.domain.Notification;
import com.sprint.mission.discodeit.notification.dto.NotificationDto;
import com.sprint.mission.discodeit.notification.repository.NotificationRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notificationRepository;

    @Transactional(readOnly = true)
    @Cacheable(value = "notifications", key = "#receiverId")
    public List<NotificationDto> findAll(UUID receiverId) {
        return notificationRepository.findAllByReceiverIdOrderByCreatedAtDesc(receiverId).stream()
            .map(n -> new NotificationDto(n.getId(), n.getCreatedAt(), n.getReceiverId(), n.getTitle(), n.getContent()))
            .toList();
    }

    @Transactional
    @CacheEvict(value = "notifications", key = "#requesterId")
    public void delete(UUID notificationId, UUID requesterId) {
        Notification notification = notificationRepository.findById(notificationId)
            .orElseThrow(NotificationNotFoundException::new);           // 없으면 404
        if (!notification.getReceiverId().equals(requesterId)) {
            throw new AccessDeniedException("본인의 알림만 확인할 수 있습니다.");  // 남의 것이면 403
        }
        notificationRepository.delete(notification);
    }
}
