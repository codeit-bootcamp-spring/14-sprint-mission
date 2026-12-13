package com.sprint.mission.discodeit.core.application.notification.port.out;

import com.sprint.mission.discodeit.core.common.persistence.CrudRepository;
import com.sprint.mission.discodeit.core.domain.Notification;

import java.util.List;
import java.util.UUID;

public interface NotificationPort extends CrudRepository<Notification, UUID> {
    List<Notification> findAllByReceiverId(UUID userId);

    List<Notification> saveAll(List<Notification> notifications);
}
