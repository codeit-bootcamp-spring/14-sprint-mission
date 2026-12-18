package com.sprint.mission.discodeit.adapter.out.event.message;

import com.sprint.mission.discodeit.core.application.message.port.out.MessageEventPublisher;
import com.sprint.mission.discodeit.core.domain.message.MessageCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MessageEventPublisherAdapter implements MessageEventPublisher {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void publish(MessageCreatedEvent event) {
        eventPublisher.publishEvent(event);
    }
}
