package com.sprint.mission.discodeit.binarycontent.application;

import com.sprint.mission.discodeit.binarycontent.domain.entity.BinaryContent;
import com.sprint.mission.discodeit.binarycontent.domain.entity.Status;
import com.sprint.mission.discodeit.binarycontent.domain.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.global.exception.CustomException;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@RequiredArgsConstructor
@Component
public class BinaryContentEventListener {
  private final BinaryContentRepository binaryContentRepository;
  private final BinaryContentStorage fileStorage;
  private final ApplicationEventPublisher publisher;

  @Async
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void storeFile(BinaryContentCreatedEvent event) {
    BinaryContent binaryContent = binaryContentRepository.getByIdOrThrow(event.binaryContentId());

    try{
      fileStorage.put(event.binaryContentId(), event.bytes());
      binaryContent.updateStatus(Status.SUCCESS);
    } catch (Exception e){
      log.error("파일 저장 실패", e);
      binaryContent.updateStatus(Status.FAIL);

      publisher.publishEvent(new BinaryContentUploadFailedEvent(
          MDC.get("requestId"),
          event.binaryContentId(),
          e.getMessage()
      ));
    }
  }
}
