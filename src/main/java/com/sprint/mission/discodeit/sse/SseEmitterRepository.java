package com.sprint.mission.discodeit.sse;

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

    public SseEmitter save(UUID receiverId, SseEmitter emitter) {
        data.compute(receiverId, (key, list) -> {
            if (list == null) {
                list = new CopyOnWriteArrayList<>();
            }
            list.add(emitter);
            return list;
        });
        return emitter;
    }

    public List<SseEmitter> findAllByReceiverId(UUID receiverId) {
        return data.getOrDefault(receiverId, List.of());
    }

    public Map<UUID, List<SseEmitter>> findAll() {
        return data;
    }

    public void delete(UUID receiverId, SseEmitter emitter) {
        data.computeIfPresent(receiverId, (key, list) -> {
            list.remove(emitter);
            return list.isEmpty() ? null : list;   // 연결이 하나도 없으면 키 삭제
        });
    }
}