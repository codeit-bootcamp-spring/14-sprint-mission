package com.sprint.mission.discodeit.core.application.user.port.out;

import com.sprint.mission.discodeit.core.domain.user.UserUpsertedEvent;

public interface UserEventPublisher {
    void publish(UserUpsertedEvent event);
}
