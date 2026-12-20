package com.sprint.mission.discodeit.adapter.in.web.common.sse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class SseService {

    private final SseEmitterRepository emitterRepository;
    private final SseMessageRepository messageRepository;

    public SseEmitter connect(UUID receiverId, UUID lastEventId) {
        SseEmitter emitter = new SseEmitter();
        emitter.onCompletion(() -> emitterRepository.remove(receiverId, emitter));
        emitter.onTimeout(() -> emitterRepository.remove(receiverId, emitter));
        emitter.onError(error -> emitterRepository.remove(receiverId, emitter));

        if (!ping(emitter)) {
            throw new SseConnectionException("SSE 초기화 핑 실패");
        }

        synchronized (messageRepository) {
            try {
                List<SseMessage> messages = new SseMessages(messageRepository.findFrom(lastEventId))
                        .replayAfter(lastEventId, receiverId);
                for (SseMessage message : messages) {
                    emitter.send(SseEmitter.event()
                            .id(message.id().toString())
                            .name(message.eventName())
                            .data(message.jsonData().getBytes(StandardCharsets.UTF_8),
                                    MediaType.APPLICATION_OCTET_STREAM));
                }
            } catch (IOException error) {
                throw new SseConnectionException("SSE 이벤트 재생 실패", error);
            }

            return emitterRepository.save(receiverId, emitter);
        }
    }

    public void send(Collection<UUID> receiverIds, String eventName, Object data) {
        SseMessage message = new SseMessage(UUID.randomUUID(), Set.copyOf(receiverIds), eventName,
                JsonMapper.shared().writeValueAsString(data));
        byte[] payload = message.jsonData().getBytes(StandardCharsets.UTF_8);

        synchronized (messageRepository) {
            messageRepository.save(message);
            Map<UUID, List<SseEmitter>> connections = message.isBroadcast()
                    ? emitterRepository.findAllConnections()
                    : emitterRepository.findConnectionsByReceiverIds(message.receiverIds());

            for (Map.Entry<UUID, List<SseEmitter>> connection : connections.entrySet()) {
                UUID receiverId = connection.getKey();
                for (SseEmitter emitter : connection.getValue()) {
                    try {
                        emitter.send(SseEmitter.event()
                                .id(message.id().toString())
                                .name(message.eventName())
                                .data(payload, MediaType.APPLICATION_OCTET_STREAM));
                    } catch (IOException | IllegalStateException error) {
                        emitterRepository.remove(receiverId, emitter);
                        log.warn("[SSE 이벤트 전송 실패] receiverId={}", receiverId, error);
                    }
                }
            }
        }
    }

    public void broadcast(String eventName, Object data) {
        send(Set.of(), eventName, data);
    }

    @Scheduled(fixedDelay = 1000 * 60 * 30)
    public void cleanUp() {
        Map<UUID, List<SseEmitter>> connections = emitterRepository.findAllConnections();

        for (Map.Entry<UUID, List<SseEmitter>> connection : connections.entrySet()) {
            for (SseEmitter emitter : connection.getValue()) {
                if (!ping(emitter)) {
                    emitterRepository.remove(connection.getKey(), emitter);
                }
            }
        }
    }

    private boolean ping(SseEmitter emitter) {
        try {
            emitter.send(SseEmitter.event().comment("ping"));
            return true;
        } catch (IOException | IllegalStateException error) {
            log.debug("SSE 핑 전송 실패", error);
            return false;
        }
    }
}
