package com.sprint.mission.discodeit.core.application.user.port.out;

import com.sprint.mission.discodeit.core.application.user.event.RoleUpdatedEvent;

public interface UserEventPublisher {
    void publish(RoleUpdatedEvent event);
}
