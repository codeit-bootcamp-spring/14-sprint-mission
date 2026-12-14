package com.sprint.mission.discodeit.event.listener;

import com.sprint.mission.discodeit.event.MessageCreatedEvent;
import com.sprint.mission.discodeit.event.RoleUpdatedEvent;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationRequiredEventListener {

    private final ReadStatusRepository readStatusRepository;
    private final NotificationService notificationService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(MessageCreatedEvent event) {
        List<UUID> receiverIds = readStatusRepository.findNotificationReceiverIds(event.channelId(), event.authorId());

        // PUBLIC 채널: "보낸 사람 (#채널명)", PRIVATE 채널(이름 없음): "보낸 사람"
        String title = event.channelName() != null
                ?event.authorName() + " (#" + event.channelName() + ")"
                :event.authorName();

        notificationService.create(receiverIds, title, event.content());
        log.debug("메시지 알림 처리: messageId={}, receivers={}", event.messageId(), receiverIds.size());
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(RoleUpdatedEvent event) {
        String title = "권한이 변경되었습니다.";
        String content = event.oldRole() +" -> " +event.newRole();

        notificationService.create(List.of(event.userId()), title, content);
        log.debug("권한 변경 알림 처리: userId={}, {}", event.userId(), content);
    }
}
