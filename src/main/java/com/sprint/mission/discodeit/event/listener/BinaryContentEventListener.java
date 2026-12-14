package com.sprint.mission.discodeit.event.listener;

import com.sprint.mission.discodeit.config.MDCLoggingInterceptor;
import com.sprint.mission.discodeit.entity.BinaryContentStatus;
import com.sprint.mission.discodeit.entity.Role;
import com.sprint.mission.discodeit.event.BinaryContentCreatedEvent;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.service.NotificationService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class BinaryContentEventListener {

    private final BinaryContentStorage binaryContentStorage;
    private final BinaryContentService binaryContentService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;

    // 메타데이터 저장 트랜잭션이 "커밋된 뒤"에만 실제 파일을 업로드한다.
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(BinaryContentCreatedEvent event) {
        try {
            binaryContentStorage.put(event.binaryContentId(), event.bytes());
            binaryContentService.updateStatus(event.binaryContentId(), BinaryContentStatus.SUCCESS);
        } catch (Exception e) {
            log.error("바이너리 컨텐츠 업로드 실패: id={}", event.binaryContentId(), e);
            binaryContentService.updateStatus(event.binaryContentId(), BinaryContentStatus.FAIL);
            notifyAdmins(event.binaryContentId(),e);
        }
    }

    private void notifyAdmins(UUID binaryContentId, Exception e) {
        String requestId = MDC.get(MDCLoggingInterceptor.REQUEST_ID);
        String title = "S3 파일 업로드 실패";
        String content = "작업: 파일 업로드 (binaryContentId=" + binaryContentId + ")\n"
                + "Request ID: " + requestId + "\n"
                + "오류: " + e.getMessage();

        List<UUID> adminIds = userRepository.findIdsByRole(Role.ADMIN);
        notificationService.create(adminIds, title, content);
    }
}
