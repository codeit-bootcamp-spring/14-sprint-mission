package com.sprint.mission.discodeit.notification.adapter.persistence;

import com.sprint.mission.discodeit.notification.application.required.NotificationQueryPort;
import com.sprint.mission.discodeit.notification.domain.Notification;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NotificationQueryAdapter implements NotificationQueryPort {
    private final NotificationJpaRepository notificationJpaRepository;

    @Override
    public List<Notification> findAllByReceiverId(UUID receiverId) {
        return notificationJpaRepository.findAllByReceiverId(receiverId);
    }
}
