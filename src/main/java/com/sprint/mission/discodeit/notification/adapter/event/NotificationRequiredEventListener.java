package com.sprint.mission.discodeit.notification.adapter.event;

import com.sprint.mission.discodeit.message.application.event.MessageCreatedEvent;
import com.sprint.mission.discodeit.notification.application.provided.command.CreateNotification.MessageCreated;
import com.sprint.mission.discodeit.notification.application.provided.command.CreateNotification.RoleChanged;
import com.sprint.mission.discodeit.notification.application.provided.command.NotificationRegister;
import com.sprint.mission.discodeit.user.application.dto.RoleUpdatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Slf4j
@RequiredArgsConstructor
public class NotificationRequiredEventListener {

  private final NotificationRegister notificationRegister;

  @TransactionalEventListener
  @Async("eventTaskExecutor")
  public void on(MessageCreatedEvent event) {
    MessageCreated messageCreated = MessageCreated.to(event.channelId(), event.authorId(),
        event.authorName(), event.channelName(),
        event.content());
    notificationRegister.register(messageCreated);
  }

  @TransactionalEventListener
  @Async("eventTaskExecutor")
  public void on(RoleUpdatedEvent event) {
    RoleChanged roleChanged = RoleChanged.to(event.userId(), event.previousrole(),
        event.newRole());
    notificationRegister.register(roleChanged);
  }

}
