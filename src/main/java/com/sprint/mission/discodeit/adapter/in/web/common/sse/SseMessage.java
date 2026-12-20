package com.sprint.mission.discodeit.adapter.in.web.common.sse;

import java.util.Set;
import java.util.UUID;

public record SseMessage(UUID id, Set<UUID> receiverIds, String eventName, String jsonData) {

    public boolean isBroadcast() {
        return receiverIds.isEmpty();
    }

    public boolean isVisibleTo(UUID receiverId) {
        return isBroadcast() || receiverIds.contains(receiverId);
    }

    public boolean isInvisibleTo(UUID receiverId) {
        return !isVisibleTo(receiverId);
    }
}
