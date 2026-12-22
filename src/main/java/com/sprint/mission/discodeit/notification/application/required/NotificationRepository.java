package com.sprint.mission.discodeit.notification.application.required;

import com.sprint.mission.discodeit.notification.domain.Notification;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository {

  Notification save(Notification notification);

  List<Notification> saveAll(List<Notification> notifications);

  Optional<Notification> findById(UUID notificationId);

  List<Notification> findAllByReceiverId(UUID receiverId);

  void deleteAllByReceiverId(UUID receiverId);

  void delete(UUID notificationId);
}
