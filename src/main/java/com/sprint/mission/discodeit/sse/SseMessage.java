package com.sprint.mission.discodeit.sse;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public record SseMessage(
    UUID eventId,
    Set<UUID> receiverIds,   // null이면 전체(broadcast)
    String eventName,
    Object data
) {
    public static SseMessage of(Collection<UUID> receiverIds, String eventName, Object data) {
        return new SseMessage(UUID.randomUUID(), Set.copyOf(receiverIds), eventName, data);
    }

    public static SseMessage broadcast(String eventName, Object data) {
        return new SseMessage(UUID.randomUUID(), null, eventName, data);
    }

    public boolean isReceivable(UUID receiverId) {
        return receiverIds == null || receiverIds.contains(receiverId);
    }

    public SseEmitter.SseEventBuilder toEvent() {
        return SseEmitter.event()
            .id(eventId.toString())   // 브라우저가 Last-Event-ID로 돌려보내는 값
            .name(eventName)
            .data(data);
    }
}