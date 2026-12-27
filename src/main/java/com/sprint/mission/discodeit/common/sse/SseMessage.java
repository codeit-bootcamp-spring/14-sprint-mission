package com.sprint.mission.discodeit.common.sse;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;

public record SseMessage(
    UUID id,
    SseEventName eventName,
    Object data,
    Set<UUID> receiverIds,
    boolean broadcast,
    Instant createdAt
) {

  public static SseMessage create(
      Collection<UUID> receiverIds,
      SseEventName eventName,
      Object data
  ) {
    return new SseMessage(UUID.randomUUID(), eventName,
        data, Set.copyOf(receiverIds), false, Instant.now());
  }

  public static SseMessage broadcast(
      SseEventName eventName, Object data
  ) {
    return new SseMessage(
        UUID.randomUUID(),
        eventName,
        data,
        Set.of(),
        true,
        Instant.now()
    );
  }

  public boolean isReceiver(UUID receiverId) {
    return broadcast || receiverIds.contains(receiverId);
  }
}
