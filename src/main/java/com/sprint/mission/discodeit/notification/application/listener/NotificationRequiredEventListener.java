package com.sprint.mission.discodeit.notification.application.listener;


import com.sprint.mission.discodeit.auth.api.event.RoleUpdatedEvent;
import com.sprint.mission.discodeit.binarycontent.api.event.S3UploadFailedEvent;
import com.sprint.mission.discodeit.channel.api.ReadStatusQueryApi;
import com.sprint.mission.discodeit.message.api.event.MessageCreatedEvent;
import com.sprint.mission.discodeit.notification.application.service.NotificationService;
import com.sprint.mission.discodeit.user.api.UserQueryApi;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationRequiredEventListener {

    private final ReadStatusQueryApi readStatusQueryApi;
    private final NotificationService notificationService;
    private final UserQueryApi userQueryApi;

    @Async("ioTaskExecutor")
    @TransactionalEventListener
    public void on(MessageCreatedEvent messageCreatedEvent) {
        List<UUID> receiverIds = readStatusQueryApi.findNotifyUserIds(messageCreatedEvent.channelId());

        String title;
        if (messageCreatedEvent.channelName() != null) {
            title = messageCreatedEvent.authorName() + " (#" + messageCreatedEvent.channelName() + ")";
        } else {
            title = messageCreatedEvent.authorName();
        }

        receiverIds.stream()
            .filter(receiverId -> !receiverId.equals(messageCreatedEvent.authorId()))
            .forEach(receiverId ->
                notificationService.create(receiverId, title, messageCreatedEvent.content())
            );
    }

    @Async("ioTaskExecutor")
    @TransactionalEventListener
    public void on(RoleUpdatedEvent event) {
        String title = "권한이 변경되었습니다.";
        String content = event.oldRole() + " -> " + event.newRole();
        notificationService.create(event.userId(), title, content);
    }

    @Async("ioTaskExecutor")
    @EventListener
    /* 관리자 한테만 가는 알림 생성 */
    public void on(S3UploadFailedEvent event) {
        String title = event.taskName();
        String content = """
          RequestId: %s
          BinaryContentId: %s
          Error: %s
          """.formatted(
            event.requestId(),
            event.binaryContentId(),
            event.errorMessage()
        ).trim();

        userQueryApi.findAdminUserIds().forEach(adminId ->
            notificationService.create(adminId, title, content)
        );
    }
}
