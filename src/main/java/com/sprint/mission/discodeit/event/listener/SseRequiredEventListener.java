package com.sprint.mission.discodeit.event.listener;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.data.NotificationDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.event.message.BinaryContentUpdatedEvent;
import com.sprint.mission.discodeit.event.message.ChannelCreatedEvent;
import com.sprint.mission.discodeit.event.message.ChannelDeletedEvent;
import com.sprint.mission.discodeit.event.message.ChannelUpdatedEvent;
import com.sprint.mission.discodeit.event.message.NotificationCreatedEvent;
import com.sprint.mission.discodeit.event.message.RoleUpdatedEvent;
import com.sprint.mission.discodeit.event.message.UserCreatedEvent;
import com.sprint.mission.discodeit.event.message.UserDeletedEvent;
import com.sprint.mission.discodeit.event.message.UserLogInOutEvent;
import com.sprint.mission.discodeit.event.message.UserUpdateEvent;
import com.sprint.mission.discodeit.service.SseService;
import com.sprint.mission.discodeit.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class SseRequiredEventListener {
    private final SseService sseService;
    private final UserService userService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(NotificationCreatedEvent event) {
        NotificationDto notification = event.getData();
        sseService.send(Set.of(notification.receiverId()), "notifications.created", notification);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(BinaryContentUpdatedEvent event) {
        sseService.broadcast("binaryContents.updated", event.getTo());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ChannelCreatedEvent event) {
        sendChannelEvent("channels.created", event.getData());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ChannelUpdatedEvent event) {
        sendChannelEvent("channels.updated", event.getTo());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ChannelDeletedEvent event) {
        sendChannelEvent("channels.created", event.getData());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(UserCreatedEvent event) {
        sseService.broadcast("users.created", event.getData());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(UserUpdateEvent event) {
        sseService.broadcast("users.updated", event.getTo());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(UserDeletedEvent event) {
        sseService.broadcast("users.deleted", event.getData());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(RoleUpdatedEvent event) {
        broadcastUserUpdated(event.getUserId());
    }

    @EventListener
    public void on(UserLogInOutEvent event) {
        log.debug("로그인 상태 변경: userId={}, loggedIn={}", event.getUserId(), event.isLoggedIn());
        broadcastUserUpdated(event.getUserId());
    }

    private void broadcastUserUpdated(UUID userId) {
        try {
            sseService.broadcast("users.updated", userService.find(userId));
        } catch (RuntimeException e) {
            log.warn("users.updated 전송 실패: usreId={}, reason={}", userId, e.getMessage());
        }
    }

    private void sendChannelEvent(String eventName, ChannelDto channel) {
        if (channel.type() == ChannelType.PUBLIC) {
            sseService.broadcast(eventName, channel);
            return;
        }
        List<UUID> participantIds = channel.participants().stream()
                .map(UserDto::id)
                .toList();
        sseService.send(participantIds, eventName, channel);
    }
}
