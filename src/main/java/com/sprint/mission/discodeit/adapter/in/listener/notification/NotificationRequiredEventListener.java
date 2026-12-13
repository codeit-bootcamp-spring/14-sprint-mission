package com.sprint.mission.discodeit.adapter.in.listener.notification;

import com.sprint.mission.discodeit.core.application.notification.port.in.NotificationUseCase;
import com.sprint.mission.discodeit.core.application.user.event.RoleUpdatedEvent;
import com.sprint.mission.discodeit.core.domain.message.MessageCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class NotificationRequiredEventListener {

    private final NotificationUseCase useCase;

    @TransactionalEventListener
    public void on(MessageCreatedEvent event) {
        String title = String.format("%s (#%s)", event.senderName(), event.channelName());
        String content = event.content();
        useCase.create(event.receiverIds(), title, content);
    }

    @TransactionalEventListener
    public void on(RoleUpdatedEvent event) {

    }
}
