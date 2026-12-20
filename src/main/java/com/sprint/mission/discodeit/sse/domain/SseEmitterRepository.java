package com.sprint.mission.discodeit.sse.domain;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Repository;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Repository
public class SseEmitterRepository {

    private final ConcurrentMap<UUID, List<SseEmitter>> data = new ConcurrentHashMap<>();

    /* sseEmitter 할당 */
    public SseEmitter save(UUID receiverId, SseEmitter sseEmitter) {
        data.compute(receiverId, (key, emitters) -> {
            if (emitters == null) {
                emitters = new CopyOnWriteArrayList<>();
            }
            emitters.add(sseEmitter);
            return emitters;
        });
        return sseEmitter;
    }
    /* 특정유저의 이미터들 가져오기 */
    public List<SseEmitter> findByReceiverId(UUID receiverId) {
        return data.getOrDefault(receiverId, List.of());
    }
    /* 여러 유저의 이미터 가져오기 */
    public List<SseEmitter> findAllByReceiverIdsIn(Collection<UUID> receiverIds) {
        return receiverIds.stream()
            .flatMap(id -> findByReceiverId(id).stream())
            .toList();
    }

    /* 모든 이미터 가져오기 */
    public Map<UUID, List<SseEmitter>> findAll() {
        return Collections.unmodifiableMap(data);
    }

    /* 이미터 지우기 */
    public void delete(UUID receiverId, SseEmitter sseEmitter) {
        data.computeIfPresent(receiverId, (key, emitters) -> {
            emitters.remove(sseEmitter);
            return emitters.isEmpty() ? null : emitters;
        });
    }

}

