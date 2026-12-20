package com.sprint.mission.discodeit.sse.domain;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import lombok.Getter;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Getter
public class SseMessage {

    private UUID eventId;
    private String eventName;
    private Object eventData;
    private Set<UUID> receiverIds;
    private boolean broadcast;

    private SseMessage(
        UUID eventId, String eventName, Object eventData, Set<UUID> receiverIds, boolean broadcast
    ) {
        this.eventId = eventId;
        this.eventName = eventName;
        this.eventData = eventData;
        this.receiverIds = receiverIds;
        this.broadcast = broadcast;
    }

    public static SseMessage create(Collection<UUID> receiverIds, String eventName,
        Object eventData) {
        return new SseMessage(
            UUID.randomUUID(),
            eventName,
            eventData,
            Set.copyOf(receiverIds),
            false
        );
    }

    public static SseMessage createBroadcast(String eventName, Object eventData) {
        return new SseMessage(
            UUID.randomUUID(),
            eventName,
            eventData,
            Set.of(),
            true
        );
    }

    public boolean isReceivable(UUID receiverId) {
        return broadcast || receiverIds.contains(receiverId);
    }

    public SseEmitter.SseEventBuilder toEvent() {
        return SseEmitter.event()
            .id(eventId.toString())
            .name(eventName)
            .data(eventData);
    }
}
