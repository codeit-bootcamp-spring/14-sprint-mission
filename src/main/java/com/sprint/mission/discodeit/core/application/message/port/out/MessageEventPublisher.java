package com.sprint.mission.discodeit.core.application.message.port.out;

import com.sprint.mission.discodeit.core.domain.message.MessageCreatedEvent;

public interface MessageEventPublisher {
    void publish(MessageCreatedEvent event);
}
