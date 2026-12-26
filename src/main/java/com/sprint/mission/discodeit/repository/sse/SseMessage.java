package com.sprint.mission.discodeit.repository.sse;


import java.util.Collection;
import java.util.Set;
import java.util.UUID;

public record SseMessage(
        UUID id,
        Set<UUID> receiverIds,
        boolean broadcast,
        String eventName,
        Object data
) {
    public static SseMessage of(Collection<UUID> receiverIds, String eventName, Object data) {
        return new SseMessage(UUID.randomUUID(), Set.copyOf(receiverIds), false, eventName, data);
    }
    public static SseMessage ofBroadcast(String eventName, Object data) {
        return new SseMessage(UUID.randomUUID(), Set.of(), true, eventName, data);
    }
    public boolean isReceivable(UUID receiverId) {
        return broadcast || receiverIds.contains(receiverId);
    }
}
