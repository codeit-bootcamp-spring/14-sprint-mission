package com.sprint.mission.discodeit.sse.application.service;

import com.sprint.mission.discodeit.sse.domain.SseEmitterRepository;
import com.sprint.mission.discodeit.sse.domain.SseMessage;
import com.sprint.mission.discodeit.sse.domain.SseMessageRepository;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Slf4j
@Service
@RequiredArgsConstructor
public class SseService {

    private final SseEmitterRepository sseEmitterRepository;
    private final SseMessageRepository sseMessageRepository;

    @Value("${sse.timeout}")
    private long timeout;

    /* sseEmitter 생성 */
    public SseEmitter connect(UUID receiverId, UUID lastEventId) {
        SseEmitter sseEmitter = new SseEmitter(timeout);

        /* 연결이 정상 종료 / 타임아웃 / 에러로 끊어지면 보관함에서 자동 삭제 */
        sseEmitter.onCompletion(() -> {
            log.debug("SSE 연결 완료: receiverId={}", receiverId);
            sseEmitterRepository.delete(receiverId, sseEmitter);
        });
        sseEmitter.onTimeout(() -> {
            log.debug("SSE 연결 타임아웃: receiverId={}", receiverId);
            sseEmitter.complete();
            sseEmitterRepository.delete(receiverId, sseEmitter);
        });
        sseEmitter.onError(ex -> {
            log.debug("SSE 연결 에러: receiverId={}, error={}", receiverId, ex.getMessage());
            sseEmitterRepository.delete(receiverId, sseEmitter);
        });

        /* sseEmitter 인메모리에서 저장소에서 관리 */
        sseEmitterRepository.save(receiverId, sseEmitter);

        /* 더미데이터 전송 */
        if (!ping(sseEmitter)) {
            sseEmitterRepository.delete(receiverId, sseEmitter);
            return sseEmitter;
        }

        /* 재연결 시 유실된 이벤트 복원 */
        if (lastEventId != null) {
            List<SseMessage> missedMessages =
                sseMessageRepository.findAllByEventIdAndReceiverId(lastEventId, receiverId);
            for (SseMessage message : missedMessages) {
                sendToEmitter(receiverId, sseEmitter, message.toEvent());
            }
        }

        return sseEmitter;
    }

    /* 특정 리시버들에게 이벤트 발행 */
    public void send(Collection<UUID> receiverIds, String eventName, Object data) {
        SseMessage message = SseMessage.create(receiverIds, eventName, data);
        sseMessageRepository.save(message);

        SseEmitter.SseEventBuilder event = message.toEvent();
        for (UUID receiverId : receiverIds) {
            for (SseEmitter sseEmitter : sseEmitterRepository.findByReceiverId(receiverId)) {
                sendToEmitter(receiverId, sseEmitter, event);
            }
        }
    }

    /* 모든 유저들에게 이벤트 발행 */
    public void broadcast(String eventName, Object data) {
        SseMessage message = SseMessage.createBroadcast(eventName, data);
        sseMessageRepository.save(message);

        SseEmitter.SseEventBuilder event = message.toEvent();
        sseEmitterRepository.findAll().forEach((receiverId, emitters) -> {
            for (SseEmitter sseEmitter : emitters) {
                sendToEmitter(receiverId, sseEmitter, event);
            }
        });
    }

    /* 30분마다 죽은 이미터 청소 */
    @Scheduled(fixedDelay = 1000 * 60 * 30)
    public void cleanUp() {
        sseEmitterRepository.findAll().forEach((receiverId, emitters) -> {
            for (SseEmitter sseEmitter : emitters) {
                if (!ping(sseEmitter)) {
                    sseEmitterRepository.delete(receiverId, sseEmitter);
                }
            }
        });
    }

    /* 청소하기 위한 헬스체크용 내부 메서드 */
    private boolean ping(SseEmitter sseEmitter) {
        try {
            sseEmitter.send(SseEmitter.event().name("ping").build());
            return true;
        } catch (IOException | IllegalStateException e) {
            log.debug("SSE ping 실패: {}", e.getMessage());
            return false;
        }
    }

    private void sendToEmitter(
        UUID receiverId,
        SseEmitter sseEmitter,
        SseEmitter.SseEventBuilder event
    ) {
        try {
            sseEmitter.send(event);
        } catch (IOException | IllegalStateException e) {
            log.debug("SSE 이벤트 전송 실패: receiverId={}, error={}", receiverId, e.getMessage());
            sseEmitter.completeWithError(e);
            sseEmitterRepository.delete(receiverId, sseEmitter);
        }
    }
}

