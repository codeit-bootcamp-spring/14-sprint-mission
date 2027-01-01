package com.sprint.mission.discodeit.repository.sse;

import org.springframework.stereotype.Repository;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 사용자별 SSE 연결(SseEmitter)을 메모리에 저장한다.
 * 한 사용자가 여러 탭을 열 수 있으므로 사용자당 여러 연결을 허용한다.
 */
@Repository
public class SseEmitterRepository {
    private final ConcurrentMap<UUID, List<SseEmitter>> data = new ConcurrentHashMap<>();

    public SseEmitter save(UUID receiverId, SseEmitter emitter) {
        // compute는 키 하나에 대해 원자적으로 실행된다 → delete와 동시에 실행돼도 연결이 사라지지 않는다.
        data.compute(receiverId, (id, emitters) -> {
            List<SseEmitter> list = (emitters == null) ? new CopyOnWriteArrayList<>() : emitters;
            list.add(emitter);
            return list;
        });
        return emitter;
    }

    public List<SseEmitter> findAllByReceiverId(UUID receiverId) {
        return data.getOrDefault(receiverId, List.of());
    }

    public Map<UUID, List<SseEmitter>> findAll() {
        return Map.copyOf(data);
    }

    public void delete(UUID receiverId, SseEmitter emitter) {
        // 마지막 연결이 빠지면 null을 돌려줘서 키까지 지운다 (빈 리스트가 쌓이지 않게).
        data.computeIfPresent(receiverId, (id, emitters) -> {
            emitters.remove(emitter);
            return emitters.isEmpty() ? null : emitters;
        });
    }
}