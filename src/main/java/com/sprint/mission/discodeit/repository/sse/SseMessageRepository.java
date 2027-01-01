package com.sprint.mission.discodeit.repository.sse;

import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * 이벤트 유실 복원용 저장소.
 * 메모리가 끝없이 늘지 않도록 최근 capacity개만 보관하고, 오래된 것부터 버린다.
 */
@Repository
public class SseMessageRepository {
    private static final int DEFAULT_CAPACITY = 1000;

    private final ConcurrentLinkedDeque<UUID> eventIdQueue = new ConcurrentLinkedDeque<>();
    private final Map<UUID, SseMessage> messages = new ConcurrentHashMap<>();
    private final int capacity;

    public SseMessageRepository() {
        this(DEFAULT_CAPACITY);
    }

    SseMessageRepository(int capacity) {   // 테스트에서 작은 용량으로 만들기 위한 생성자
        this.capacity = capacity;
    }

    public SseMessage save(SseMessage message) {
        messages.put(message.id(), message);
        eventIdQueue.addLast(message.id());

        while (eventIdQueue.size() > capacity) {
            UUID oldestId = eventIdQueue.pollFirst();
            if (oldestId != null) {
                messages.remove(oldestId);
            }
        }
        return message;
    }

    /**
     * lastEventId 다음에 저장된 이벤트 중 receiverId가 받아야 하는 것만 순서대로 돌려준다.
     * lastEventId가 이미 버려졌거나 모르는 ID면 빈 목록을 돌려준다.
     */
    public List<SseMessage> findAllByEventIdAfterAndReceiverId(UUID lastEventId, UUID receiverId) {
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