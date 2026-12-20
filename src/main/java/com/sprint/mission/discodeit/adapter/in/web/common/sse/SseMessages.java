package com.sprint.mission.discodeit.adapter.in.web.common.sse;

import java.util.List;
import java.util.UUID;

public class SseMessages {

    private final List<SseMessage> messages;

    public SseMessages(List<SseMessage> messages) {
        this.messages = List.copyOf(messages);
    }

    public List<SseMessage> replayAfter(UUID lastEventId, UUID receiverId) {
        if (messages.isEmpty() || !messages.getFirst().id().equals(lastEventId) || messages.getFirst().isInvisibleTo(receiverId)) {
            return List.of();
        }

        return messages.stream()
                .skip(1)
                .filter(message -> message.isVisibleTo(receiverId))
                .toList();
    }
}
