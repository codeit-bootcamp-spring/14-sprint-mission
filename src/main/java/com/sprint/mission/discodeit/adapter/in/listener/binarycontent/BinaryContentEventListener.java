package com.sprint.mission.discodeit.adapter.in.listener.binarycontent;

import com.sprint.mission.discodeit.core.application.binarycontent.service.BinaryContentUploadService;
import com.sprint.mission.discodeit.core.application.binarycontent.event.BinaryContentCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.UUID;

@Async
@Slf4j
@Component
@RequiredArgsConstructor
public class BinaryContentEventListener {

    private final BinaryContentUploadService uploadService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void handle(BinaryContentCreatedEvent event) {
        UUID uploadedBinaryContentId = uploadService.upload(event.binaryContentId(), event.content());
        log.info("[BinaryContent 업로드]: binaryContentId={}", uploadedBinaryContentId);
    }
}
