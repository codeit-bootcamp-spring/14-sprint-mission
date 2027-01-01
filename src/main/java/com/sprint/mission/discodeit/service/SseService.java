package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.repository.sse.SseEmitterRepository;
import com.sprint.mission.discodeit.repository.sse.SseMessage;
import com.sprint.mission.discodeit.repository.sse.SseMessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Collection;
import java.util.UUID;


@Slf4j
@Service
@RequiredArgsConstructor
public class SseService {
    private static final long DEFAULT_TIMEOUT = 1000L * 60 * 60;   // 1시간 후 끊김 → 브라우저가 자동 재연결
    private static final String PING_EVENT = "ping";
    public static final String SSE_TOPIC = "discodeit.SseMessage";

    private final SseEmitterRepository emitterRepository;
    private final SseMessageRepository messageRepository;
    private final KafkaTemplate<String, String > kafkaTemplate;
    private final ObjectMapper objectMapper;

    public SseEmitter connect(UUID receiverId, UUID lastEventId) {
        SseEmitter emitter = new SseEmitter(DEFAULT_TIMEOUT);

        // 정상 종료, 타임아웃, 에러 어느 경우든 마지막엔 onCompletion이 호출된다.
        emitter.onCompletion(() -> {
            log.debug("SSE 연결 종료: receiverId={}", receiverId);
            emitterRepository.delete(receiverId, emitter);
        });
        emitter.onTimeout(emitter::complete);
        emitter.onError(e -> {
            log.debug("SSE 연결 에러: receiverId={}, message={}", receiverId, e.getMessage());
            emitterRepository.delete(receiverId, emitter);
        });

        emitterRepository.save(receiverId, emitter);
        log.info("SSE 연결: receiverId={}, lastEventId={}", receiverId, lastEventId);

        // 첫 이벤트를 바로 보내야 연결이 열린다(onopen). 아무것도 안 보내면 클라이언트가 계속 대기한다.
        ping(emitter);

        if (lastEventId != null) {
            messageRepository.findAllByEventIdAfterAndReceiverId(lastEventId, receiverId)
                    .forEach(message -> sendTo(receiverId, emitter, message));
        }
        return emitter;
    }

    public void send(Collection<UUID> receiverIds, String eventName, Object data) {
        publish(SseMessage.of(receiverIds, eventName, data));
    }

    public void broadcast(String eventName, Object data) {
        publish(SseMessage.ofBroadcast(eventName, data));
    }

    public void deliver(SseMessage message) {
        messageRepository.save(message);

        if (message.broadcast()) {
            emitterRepository.findAll().forEach((receiverId, emitters) -> emitters.forEach(
                    emitter -> sendTo(receiverId, emitter, message)
            ));
            return;
        }
        message.receiverIds().forEach(receiverId -> emitterRepository.findAllByReceiverId(receiverId)
                .forEach(emitter -> sendTo(receiverId, emitter, message)));
    }

    private void publish(SseMessage message) {
        kafkaTemplate.send(SSE_TOPIC, objectMapper.writeValueAsString(message));
    }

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
            emitter.send(SseEmitter.event().name(PING_EVENT).data(PING_EVENT));
            return true;
        } catch (IOException | IllegalStateException e) {
            return false;   // 이미 끊긴 연결
        }
    }

    private void sendTo(UUID receiverId, SseEmitter emitter, SseMessage message) {
        try {
            emitter.send(SseEmitter.event()
                    .id(message.id().toString())
                    .name(message.eventName())
                    .data(message.data()));
        } catch (IOException | IllegalStateException e) {
            log.debug("SSE 전송 실패, 연결 제거: receiverId={}, eventName={}", receiverId, message.eventName());
            emitterRepository.delete(receiverId, emitter);
        }
    }
}