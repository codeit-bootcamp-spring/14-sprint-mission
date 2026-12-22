package com.sprint.mission.discodeit.notification.adapter.persistence;

import com.sprint.mission.discodeit.notification.domain.Notification;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationJpaRepository extends JpaRepository<Notification, UUID> {


  void deleteAllByUser_Id(UUID userId);

  List<Notification> findAllByUser_IdOrderByIdDesc(UUID userId);
}
