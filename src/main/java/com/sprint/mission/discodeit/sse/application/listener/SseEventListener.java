package com.sprint.mission.discodeit.sse.application.listener;


import com.sprint.mission.discodeit.auth.api.event.UserOnlineStatusChangedEvent;
import com.sprint.mission.discodeit.binarycontent.api.event.BinaryContentUpdatedEvent;
import com.sprint.mission.discodeit.channel.api.event.ChannelCreatedEvent;
import com.sprint.mission.discodeit.channel.api.event.ChannelDeletedEvent;
import com.sprint.mission.discodeit.channel.api.event.ChannelUpdatedEvent;
import com.sprint.mission.discodeit.channel.web.dto.ChannelDto;
import com.sprint.mission.discodeit.notification.api.NotificationCreatedEvent;
import com.sprint.mission.discodeit.sse.application.service.SseService;
import com.sprint.mission.discodeit.user.api.UserQueryApi;
import com.sprint.mission.discodeit.user.api.event.UserCreatedEvent;
import com.sprint.mission.discodeit.user.api.event.UserDeletedEvent;
import com.sprint.mission.discodeit.user.api.event.UserUpdatedEvent;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class SseEventListener {

    private final SseService sseService;
    private final UserQueryApi userQueryApi;

    @Async("ioTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(NotificationCreatedEvent notificationCreatedEvent) {
        sseService.send(
            List.of(notificationCreatedEvent.notificationDto().receiverId()),
            "notifications.created",
            notificationCreatedEvent.notificationDto()
        );
    }

    @Async("ioTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(BinaryContentUpdatedEvent event) {
        sseService.broadcast("binaryContents.updated", event.binaryContentDto());
    }

    @Async("ioTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ChannelCreatedEvent event) {
        sendChannelEvent("channels.created", event.channelDto());
    }

    @Async("ioTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ChannelUpdatedEvent event) {
        sendChannelEvent("channels.updated", event.channelDto());
    }

    @Async("ioTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ChannelDeletedEvent event) {
        sendChannelEvent("channels.deleted", event.channelDto());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(UserCreatedEvent event) {
        sseService.broadcast("users.created", event.userDto());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(UserUpdatedEvent event) {
        sseService.broadcast("users.updated", event.userDto());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(UserDeletedEvent event) {
        sseService.broadcast("users.deleted", event.userDto());
    }

    @EventListener
    public void on(UserOnlineStatusChangedEvent event) {
        userQueryApi.findInfo(event.userId())
            .ifPresent(userInfo -> sseService.broadcast("users.updated", userInfo));
    }

    private void sendChannelEvent(String eventName, ChannelDto channelDto) {
        if (channelDto.isPrivate()) {
            sseService.send(channelDto.participantIds(), eventName, channelDto);
            return;
        }
        sseService.broadcast(eventName, channelDto);
    }
}
