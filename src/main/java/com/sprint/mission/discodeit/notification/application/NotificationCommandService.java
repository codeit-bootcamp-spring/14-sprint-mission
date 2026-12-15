package com.sprint.mission.discodeit.notification.application;

import com.sprint.mission.discodeit.notification.application.provided.command.NotificationCommand;
import com.sprint.mission.discodeit.notification.application.required.NotificationRepository;
import com.sprint.mission.discodeit.notification.domain.Notification;
import com.sprint.mission.discodeit.user.domain.Role;
import com.sprint.mission.discodeit.user.domain.User;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationCommandService implements NotificationCommand {

  private final NotificationRepository notificationRepository;


  @Override
  public void registerRoleChanged(User receiver, Role previousRole, Role newRole) {
    Notification notification = Notification.roleChanged(receiver, previousRole, newRole);
    notificationRepository.save(notification);
  }

  @Override
  public void registerMessageCreated(List<User> receivers, String authorName, String channelName,
      String content) {
    List<Notification> notifications = receivers.stream()
        .map(receiver -> Notification.messageCreated(
            receiver,
            authorName,
            channelName,
            content
        )).toList();
    notificationRepository.saveAll(notifications);
  }

  @Override
  public void delete(UUID notificationId) {
    notificationRepository.delete(notificationId);
  }

  @Override
  public void deleteAllByReceiverId(UUID receiverId) {
    notificationRepository.deleteAllByReceiverId(receiverId);
  }


}
