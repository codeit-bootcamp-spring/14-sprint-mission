package com.sprint.mission.discodeit.adapter.out.event.binarycontent;

import com.sprint.mission.discodeit.core.application.binarycontent.event.BinaryContentUploadFailedEvent;
import com.sprint.mission.discodeit.core.application.binarycontent.port.out.BinaryContentEventPublisher;
import com.sprint.mission.discodeit.core.application.binarycontent.event.BinaryContentCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BinaryContentEventPublisherAdapter implements BinaryContentEventPublisher {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void publish(BinaryContentCreatedEvent event) {
        eventPublisher.publishEvent(event);
    }

    @Override
    public void publish(BinaryContentUploadFailedEvent event) {
        eventPublisher.publishEvent(event);
    }
}
