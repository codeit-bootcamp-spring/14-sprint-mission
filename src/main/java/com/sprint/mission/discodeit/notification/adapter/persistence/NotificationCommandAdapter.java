package com.sprint.mission.discodeit.notification.adapter.persistence;

import com.sprint.mission.discodeit.notification.application.required.NotificationCommandPort;
import com.sprint.mission.discodeit.notification.domain.Notification;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@RequiredArgsConstructor
@Repository
public class NotificationCommandAdapter implements NotificationCommandPort {
    private final NotificationJpaRepository notificationJpaRepository;

    @Override
    public Notification save(Notification notification) {
        return notificationJpaRepository.save(notification);
    }

    @Override
    public List<Notification> saveAll(List<Notification> notifications) {
        return notificationJpaRepository.saveAll(notifications);
    }
}
