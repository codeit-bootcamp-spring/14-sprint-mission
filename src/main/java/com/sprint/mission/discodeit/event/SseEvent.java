package com.sprint.mission.discodeit.event;

import java.util.Collection;
import java.util.UUID;

public record SseEvent(Collection<UUID> receiverIds, String eventName, Object data) {

    public static SseEvent to(Collection<UUID> receiverIds, String eventName, Object data) {
        return new SseEvent(receiverIds, eventName, data);
    }

    public static SseEvent broadcast(String eventName, Object data) {
        return new SseEvent(null, eventName, data);
    }
}
