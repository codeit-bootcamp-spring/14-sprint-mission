package com.sprint.mission.discodeit.adapter.out.persistence.repository.notification;

import com.sprint.mission.discodeit.core.domain.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface NotificationJpaRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findAllByReceiverId(UUID receiverId);
}
