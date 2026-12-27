package com.sprint.mission.discodeit.event.listener;

import com.sprint.mission.discodeit.config.MdcLoggingFilter;
import com.sprint.mission.discodeit.entity.BinaryContentStatus;
import com.sprint.mission.discodeit.entity.Notification;
import com.sprint.mission.discodeit.entity.Role;
import com.sprint.mission.discodeit.event.BinaryContentCreatedEvent;
import com.sprint.mission.discodeit.event.BinaryContentDeletedEvent;
import com.sprint.mission.discodeit.repository.NotificationRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.IService.IBinaryContentService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class BinaryContentEventListener {

    private final BinaryContentStorage binaryContentStorage;
    private final IBinaryContentService binaryContentService;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final CacheManager cacheManager;

    // 업로드: 메타데이터 커밋 후 실행
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(BinaryContentCreatedEvent event) {
        try {
            binaryContentStorage.put(event.binaryContentId(), event.bytes());
            binaryContentService.updateStatus(event.binaryContentId(), BinaryContentStatus.SUCCESS);
        } catch (Exception e) {
            log.error("[BINARY_UPLOAD_FAILED] binaryContentId={}", event.binaryContentId(), e);
            binaryContentService.updateStatus(event.binaryContentId(), BinaryContentStatus.FAIL);
            notifyAdmins(event.binaryContentId(), e);
        }
    }

    // 삭제: 메타데이터 삭제가 커밋된 후에만 실제 파일 삭제 (롤백되면 실행 안 됨)
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleDeleted(BinaryContentDeletedEvent event) {
        try {
            binaryContentStorage.delete(event.binaryContentId());
        } catch (Exception e) {
            log.error("[BINARY_DELETE_FAILED] binaryContentId={}", event.binaryContentId(), e);
        }
    }

    private void notifyAdmins(UUID binaryContentId, Exception e) {
        String content = """
            Task: S3 바이너리 업로드
            RequestId: %s
            BinaryContentId: %s
            Error: %s""".formatted(MDC.get(MdcLoggingFilter.REQUEST_ID), binaryContentId, e.getMessage());

        List<Notification> notifications = userRepository.findAllByRole(Role.ADMIN).stream()
            .map(admin -> new Notification(admin.getId(), "바이너리 업로드 실패", content))
            .toList();
        notificationRepository.saveAll(notifications);

        Cache cache = cacheManager.getCache("userNotifications");
        if (cache != null) {
            notifications.forEach(n -> cache.evict(n.getReceiverId()));
        }
    }
}