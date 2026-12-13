package com.sprint.mission.discodeit.adapter.in.listener.notification;

import com.sprint.mission.discodeit.core.application.binarycontent.event.BinaryContentUploadFailedEvent;
import com.sprint.mission.discodeit.core.application.notification.port.in.NotificationUseCase;
import com.sprint.mission.discodeit.core.application.user.event.RoleUpdatedEvent;
import com.sprint.mission.discodeit.core.domain.message.MessageCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Objects;

@Async
@Component
@RequiredArgsConstructor
public class NotificationRequiredEventListener {

    private final NotificationUseCase useCase;

    @TransactionalEventListener
    public void on(MessageCreatedEvent event) {
        String title = String.format("%s (#%s)", event.senderName(), event.channelName());
        String content = event.content();
        useCase.createMessageNotifications(event.receiverIds(), event.channelId(), title, content);
    }

    @TransactionalEventListener
    public void on(RoleUpdatedEvent event) {
        String title = "권한이 변경되었습니다.";
        String content = String.format("%s -> %s", event.oldRole(), event.newRole());
        useCase.createRoleChangeNotification(event.userId(), title, content);
    }

    @TransactionalEventListener
    public void on(BinaryContentUploadFailedEvent event) {
        String title = "S3 업로드 실패";
        String content = """
                RequestId: %s
                BinaryContentId: %s
                Error: %s"""
                .formatted(
                        Objects.toString(event.requestId(), "-"),
                        event.binaryContentId(),
                        event.message()
                );
        useCase.createUploadFailedNotificationForAdmin(title, content);
    }
}
