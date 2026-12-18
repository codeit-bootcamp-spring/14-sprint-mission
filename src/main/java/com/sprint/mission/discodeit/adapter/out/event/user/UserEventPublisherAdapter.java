package com.sprint.mission.discodeit.adapter.out.event.user;

import com.sprint.mission.discodeit.core.application.user.event.RoleUpdatedEvent;
import com.sprint.mission.discodeit.core.application.user.port.out.UserEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserEventPublisherAdapter implements UserEventPublisher {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void publish(RoleUpdatedEvent event) {
        eventPublisher.publishEvent(event);
    }
}
