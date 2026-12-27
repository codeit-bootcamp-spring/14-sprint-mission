package com.sprint.mission.discodeit.binarycontent.adapter.event;

import com.sprint.mission.discodeit.binarycontent.application.event.BinaryContentCreatedEvent;
import com.sprint.mission.discodeit.binarycontent.application.provided.command.BinaryContentChecker;
import com.sprint.mission.discodeit.binarycontent.application.required.BinaryContentStorage;
import com.sprint.mission.discodeit.common.DeletionEvent;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class BinaryContentEventListener {

  private final BinaryContentStorage storage;
  private final BinaryContentChecker contentChecker;


  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onDeleted(DeletionEvent<List<UUID>> event) {
    storage.deleteAll(event.getValue());
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  @Async("eventTaskExecutor")
  public void onCreated(BinaryContentCreatedEvent event) {

    try {
      storage.put(event.binaryContentId(), event.bytes());
    } catch (RuntimeException e) {
      log.error("파일 업로드 실패 id={}", event.binaryContentId(), e);
      contentChecker.checkAndMarkFailed(event.binaryContentId());
      return;
    }
    contentChecker.checkAndMarkSucceeded(event.binaryContentId());

  }


}
