package com.sprint.mission.discodeit.adapter.in.web.common.sse;

import org.springframework.stereotype.Repository;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Repository
public class SseEmitterRepository {

    private final ConcurrentMap<UUID, List<SseEmitter>> data = new ConcurrentHashMap<>();

    public SseEmitter save(UUID receiverId, SseEmitter emitter) {
        data.compute(receiverId, (id, current) -> {
            List<SseEmitter> emitters = new ArrayList<>(current == null ? List.of() : current);
            emitters.add(emitter);
            return List.copyOf(emitters);
        });

        return emitter;
    }

    public void remove(UUID receiverId, SseEmitter emitter) {
        data.computeIfPresent(receiverId, (id, current) -> {
            List<SseEmitter> emitters = new ArrayList<>(current);
            emitters.remove(emitter);
            return emitters.isEmpty() ? null : List.copyOf(emitters);
        });
    }

    public Map<UUID, List<SseEmitter>> findAllConnections() {
        return Map.copyOf(data);
    }

    public Map<UUID, List<SseEmitter>> findConnectionsByReceiverIds(Collection<UUID> receiverIds) {
        Map<UUID, List<SseEmitter>> connections = new HashMap<>();
        for (UUID receiverId : receiverIds) {
            List<SseEmitter> emitters = data.get(receiverId);
            if (emitters != null) {
                connections.put(receiverId, emitters);
            }
        }
        return Map.copyOf(connections);
    }
}
