package com.sprint.mission.discodeit.sse;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import org.springframework.stereotype.Repository;

@Repository
public class SseMessageRepository {

    private static final int MAX_SIZE = 1000;

    private final ConcurrentLinkedDeque<UUID> eventIdQueue = new ConcurrentLinkedDeque<>();
    private final Map<UUID, SseMessage> messages = new ConcurrentHashMap<>();

    public SseMessage save(SseMessage message) {
        messages.put(message.eventId(), message);
        eventIdQueue.addLast(message.eventId());

        while (messages.size() > MAX_SIZE) {
            UUID oldest = eventIdQueue.pollFirst();
            if (oldest == null) break;
            messages.remove(oldest);
        }
        return message;
    }


    public List<SseMessage> findAllAfter(UUID lastEventId, UUID receiverId) {
        List<SseMessage> result = new ArrayList<>();
        boolean found = false;
        for (UUID eventId : eventIdQueue) {
            if (found) {
                SseMessage message = messages.get(eventId);
                if (message != null && message.isReceivable(receiverId)) {
                    result.add(message);
                }
            } else if (eventId.equals(lastEventId)) {
                found = true;
            }
        }
        return result;
    }
}