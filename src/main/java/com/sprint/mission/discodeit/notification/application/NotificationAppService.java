package com.sprint.mission.discodeit.notification.application;

import com.sprint.mission.discodeit.notification.application.provided.command.CreateNotification;
import com.sprint.mission.discodeit.notification.application.provided.command.NotificationCommand;
import com.sprint.mission.discodeit.notification.application.provided.command.NotificationRegister;
import com.sprint.mission.discodeit.notification.application.provided.command.NotificationRemover;
import com.sprint.mission.discodeit.notification.application.provided.query.NotificationEntityFinder;
import com.sprint.mission.discodeit.notification.domain.Notification;
import com.sprint.mission.discodeit.notification.domain.NotificationRecipientPolicy;
import com.sprint.mission.discodeit.readstatus.application.provided.query.ReadStatusEntityFinder;
import com.sprint.mission.discodeit.readstatus.domain.ReadStatus;
import com.sprint.mission.discodeit.user.application.provided.query.UserEntityFinder;
import com.sprint.mission.discodeit.user.domain.User;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationAppService implements NotificationRegister, NotificationRemover {

  private final UserEntityFinder userEntityFinder;
  private final ReadStatusEntityFinder readStatusEntityFinder;
  private final NotificationCommand notificationCommand;
  private final NotificationEntityFinder notificationEntityFinder;
  private final NotificationRecipientPolicy recipientPolicy;

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void register(CreateNotification command) {
    switch (command) {
      case CreateNotification.RoleChanged(
          var receiverId,
          var previousRole,
          var newRole
      ) -> {
        User receiver = userEntityFinder.getEntityById(receiverId);
        notificationCommand.registerRoleChanged(receiver, previousRole, newRole);
      }
      case CreateNotification.MessageCreated(
          var channelId,
          var authorId,
          var authorName,
          var channelName,
          var content
      ) -> {
        List<ReadStatus> readStatuses = readStatusEntityFinder.getEntitiesByChannelId(
            channelId);

        List<User> receivers = recipientPolicy.selectRecipients(readStatuses, authorId);
        notificationCommand.registerMessageCreated(
            receivers,
            authorName,
            channelName,
            content
        );
      }
    }
  }

  @Override
  public void remove(UUID notificationId, UUID requestId) {
    Notification notification = notificationEntityFinder.getEntityById(notificationId);
    notification.validateReceiver(requestId);
    notificationCommand.delete(notificationId);
  }
}
