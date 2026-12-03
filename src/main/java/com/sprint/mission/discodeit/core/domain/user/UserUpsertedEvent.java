package com.sprint.mission.discodeit.core.domain.user;

import java.util.UUID;

public record UserUpsertedEvent(UUID binaryContentId,
                                byte[] content) {
    public static UserUpsertedEvent of(UUID id, byte[] content) {
        return new UserUpsertedEvent(id, content);
    }
}
