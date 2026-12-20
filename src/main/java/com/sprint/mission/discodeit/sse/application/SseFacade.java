package com.sprint.mission.discodeit.sse.application;

import com.sprint.mission.discodeit.sse.application.service.SseService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Component
@RequiredArgsConstructor
public class SseFacade {

    private final SseService sseService;

    public SseEmitter connect(UUID receiverId, UUID lastEventId) {
        return sseService.connect(receiverId, lastEventId);
    }
}
