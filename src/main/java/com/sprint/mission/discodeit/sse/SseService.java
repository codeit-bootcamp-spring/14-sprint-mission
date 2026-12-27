package com.sprint.mission.discodeit.sse;

import java.io.IOException;
import java.util.Collection;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Slf4j
@Service
@RequiredArgsConstructor
public class SseService {

    private static final long TIMEOUT = 1000L * 60 * 60;   // 1시간 후 연결 만료 → 브라우저가 자동 재연결

    private final SseEmitterRepository emitterRepository;
    private final SseMessageRepository messageRepository;

    public SseEmitter connect(UUID receiverId, UUID lastEventId) {
        SseEmitter emitter = new SseEmitter(TIMEOUT);
        emitterRepository.save(receiverId, emitter);

        // 끝나거나, 시간 초과거나, 에러나면 저장소에서 제거
        emitter.onCompletion(() -> emitterRepository.delete(receiverId, emitter));
        emitter.onTimeout(() -> emitterRepository.delete(receiverId, emitter));
        emitter.onError(e -> emitterRepository.delete(receiverId, emitter));

        // 연결 직후 더미 이벤트: 안 보내면 첫 이벤트가 올 때까지 응답이 열리지 않음
        ping(emitter);

        // 재연결이면 놓친 이벤트 다시 보내기
        if (lastEventId != null) {
            messageRepository.findAllAfter(lastEventId, receiverId)
                .forEach(message -> sendTo(receiverId, emitter, message));
        }
        return emitter;
    }

    public void send(Collection<UUID> receiverIds, String eventName, Object data) {
        SseMessage message = messageRepository.save(SseMessage.of(receiverIds, eventName, data));
        receiverIds.forEach(receiverId ->
            emitterRepository.findAllByReceiverId(receiverId)
                .forEach(emitter -> sendTo(receiverId, emitter, message)));
    }

    public void broadcast(String eventName, Object data) {
        SseMessage message = messageRepository.save(SseMessage.broadcast(eventName, data));
        emitterRepository.findAll().forEach((receiverId, emitters) ->
            emitters.forEach(emitter -> sendTo(receiverId, emitter, message)));
    }

    // 30분마다 ping → 실패하면 끊긴 연결로 보고 제거
    @Scheduled(fixedDelay = 1000 * 60 * 30)
    public void cleanUp() {
        emitterRepository.findAll().forEach((receiverId, emitters) ->
            emitters.forEach(emitter -> {
                if (!ping(emitter)) {
                    emitterRepository.delete(receiverId, emitter);
                }
            }));
    }

    private boolean ping(SseEmitter emitter) {
        try {
            emitter.send(SseEmitter.event().name("ping").data("ping"));
            return true;
        } catch (IOException | IllegalStateException e) {
            return false;
        }
    }

    private void sendTo(UUID receiverId, SseEmitter emitter, SseMessage message) {
        try {
            emitter.send(message.toEvent());
        } catch (IOException | IllegalStateException e) {
            log.debug("SSE 전송 실패, 연결 제거: receiverId={}", receiverId);
            emitterRepository.delete(receiverId, emitter);
        }
    }
}