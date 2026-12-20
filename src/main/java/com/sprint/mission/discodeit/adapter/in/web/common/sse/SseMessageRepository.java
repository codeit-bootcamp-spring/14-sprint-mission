package com.sprint.mission.discodeit.adapter.in.web.common.sse;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

@Repository
public class SseMessageRepository {

    private final ConcurrentLinkedDeque<UUID> eventIdQueue = new ConcurrentLinkedDeque<>();
    private final Map<UUID, SseMessage> messages = new ConcurrentHashMap<>();

    public void save(SseMessage message) {
        if (messages.putIfAbsent(message.id(), message) == null) {
            eventIdQueue.addLast(message.id());
        }
    }

    public List<SseMessage> findFrom(UUID eventId) {
        if (eventId == null) {
            return List.of();
        }

        return eventIdQueue.stream()
                .dropWhile(id -> !id.equals(eventId))
                .map(messages::get)
                .filter(Objects::nonNull)
                .toList();
    }
}
