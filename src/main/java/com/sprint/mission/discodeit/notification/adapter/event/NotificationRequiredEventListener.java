package com.sprint.mission.discodeit.notification.adapter.event;

import com.sprint.mission.discodeit.binarycontent.application.BinaryContentUploadFailedEvent;
import com.sprint.mission.discodeit.message.domain.event.MessageCreatedEvent;
import com.sprint.mission.discodeit.notification.application.NotificationUseCase;
import com.sprint.mission.discodeit.user.domain.event.RoleUpdatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@RequiredArgsConstructor
@Component
public class NotificationRequiredEventListener {
  private final NotificationUseCase notificationUseCase;

  @Async
  @Transactional(propagation= Propagation.REQUIRES_NEW)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void on(MessageCreatedEvent event) {
    notificationUseCase.createForMessage(event.messageId());
  }

  @Async
  @Transactional(propagation= Propagation.REQUIRES_NEW)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void on(RoleUpdatedEvent event) {
    notificationUseCase.createForUserRole(event.userId(), event.prevRole(), event.postRole());
  }

  @Async
  @Transactional(propagation= Propagation.REQUIRES_NEW)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void on(BinaryContentUploadFailedEvent event) {
    notificationUseCase.createForBinaryContentUploadFail(event.requestId(), event.binaryContentId(), event.errorMessage());
  }
}
