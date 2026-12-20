package com.sprint.mission.discodeit.sse.domain;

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

    /* 이벤트 적재하는 이벤트 큐, 순서가있다. */
    private final ConcurrentLinkedDeque<UUID> eventIdQueue = new ConcurrentLinkedDeque<>();
    /* 이벤트 객체를 저장하는 맵 */
    private final Map<UUID, SseMessage> messages = new ConcurrentHashMap<>();

    public SseMessage save(SseMessage sseMessage) {
        UUID eventId = sseMessage.getEventId();
        messages.put(eventId, sseMessage);
        eventIdQueue.addLast(eventId);

        while (messages.size() > MAX_SIZE) {
            UUID oldestEventId = eventIdQueue.pollFirst();
            if (oldestEventId == null) {
                break;
            }
            messages.remove(oldestEventId);
        }

        return sseMessage;
    }

    /* 유실된 이벤트 가져오기 */
    public List<SseMessage> findAllByEventIdAndReceiverId(UUID lastEventId, UUID receiverId) {
        boolean found = false;
        List<SseMessage> result = new ArrayList<>();

        /* 최근에 들어온 이벤트 아이디 찾기 */
        for (UUID eventId : eventIdQueue) {
            if (!found) {
                if (eventId.equals(lastEventId)) {
                    found = true;
                }
                continue;
            }
            /* 유실된 이벤트들 결과 리스트에 적재 */
            SseMessage message = messages.get(eventId);
            if (message != null && message.isReceivable(receiverId)) {
                result.add(message);
            }
        }
        return result;
    }

}

