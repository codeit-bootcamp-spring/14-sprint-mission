package com.sprint.mission.discodeit.notification.adapter.persistence;

import com.sprint.mission.discodeit.notification.application.required.NotificationRepository;
import com.sprint.mission.discodeit.notification.domain.Notification;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NotificationRepositoryAdapter implements NotificationRepository {

  private final NotificationJpaRepository jpaRepository;


  @Override
  public Notification save(Notification notification) {
    return jpaRepository.save(notification);
  }

  @Override
  public List<Notification> saveAll(List<Notification> notifications) {
    return jpaRepository.saveAll(notifications);
  }

  @Override
  public Optional<Notification> findById(UUID notificationId) {
    return jpaRepository.findById(notificationId);
  }

  @Override
  public List<Notification> findAllByReceiverId(UUID receiverId) {
    return jpaRepository.findAllByUser_IdOrderByIdDesc(receiverId);
  }

  @Override
  public void deleteAllByReceiverId(UUID receiverId) {
    jpaRepository.deleteAllByUser_Id(receiverId);
  }

  @Override
  public void delete(UUID notificationId) {
    jpaRepository.deleteById(notificationId);
  }
}
