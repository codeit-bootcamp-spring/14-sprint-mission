package com.sprint.mission.discodeit.sse.application.listener;


import com.sprint.mission.discodeit.binarycontent.api.event.BinaryContentUpdatedEvent;
import com.sprint.mission.discodeit.notification.api.NotificationCreatedEvent;
import com.sprint.mission.discodeit.sse.application.service.SseService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class SseEventListener {

    private final SseService sseService;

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
}
