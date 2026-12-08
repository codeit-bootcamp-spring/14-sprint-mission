package com.sprint.mission.discodeit.core.application.binarycontent.port.out;

import com.sprint.mission.discodeit.core.application.binarycontent.event.BinaryContentCreatedEvent;

public interface BinaryContentEventPublisher {
    void publish(BinaryContentCreatedEvent event);
}
