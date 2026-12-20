package com.sprint.mission.discodeit.auth.api.event;

import java.util.UUID;

public record UserOnlineStatusChangedEvent(
    UUID userId,
    boolean online
) {

}
