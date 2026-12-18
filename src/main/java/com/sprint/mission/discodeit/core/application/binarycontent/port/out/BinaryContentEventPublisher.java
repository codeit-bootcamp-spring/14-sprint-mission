package com.sprint.mission.discodeit.core.application.binarycontent.port.out;

import com.sprint.mission.discodeit.core.application.binarycontent.event.BinaryContentCreatedEvent;
import com.sprint.mission.discodeit.core.application.binarycontent.event.BinaryContentUploadFailedEvent;

public interface BinaryContentEventPublisher {
    void publish(BinaryContentCreatedEvent event);

    void publish(BinaryContentUploadFailedEvent event);
}
