package com.sprint.mission.discodeit.binaryContent.event;

import org.slf4j.MDC;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.sprint.mission.discodeit.binaryContent.application.BinaryContentService;
import com.sprint.mission.discodeit.binaryContent.domain.BinaryContentStatus;
import com.sprint.mission.discodeit.binaryContent.storage.BinaryContentUploader;
import com.sprint.mission.discodeit.notification.event.S3UploadFailedEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class BinaryContentEventListener {
    private final BinaryContentUploader binaryContentUploader;
    private final BinaryContentService binaryContentService;
    private final ApplicationEventPublisher eventPublisher;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(BinaryContentCreatedEvent event) {
        try {
            binaryContentUploader.upload(event.binaryContentId(), event.bytes());
            binaryContentService.updateStatus(event.binaryContentId(), BinaryContentStatus.SUCCESS);
        } catch (RuntimeException e) {
            log.error("바이너리 데이터 저장 실패 - id = {}", event.binaryContentId(), e);
            binaryContentService.updateStatus(event.binaryContentId(), BinaryContentStatus.FAIL);
            eventPublisher.publishEvent(new S3UploadFailedEvent(
                event.binaryContentId(), MDC.get("requestId"), e.getMessage()));
        }
    }
}
