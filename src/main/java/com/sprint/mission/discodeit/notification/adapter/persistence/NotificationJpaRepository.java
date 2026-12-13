package com.sprint.mission.discodeit.notification.adapter.persistence;

import com.sprint.mission.discodeit.notification.domain.Notification;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationJpaRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findAllByReceiverId(UUID receiverId);
}
