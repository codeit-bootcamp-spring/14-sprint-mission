package com.sprint.mission.discodeit.sse.web;

import com.sprint.mission.discodeit.sse.application.SseFacade;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;


@RestController
@RequiredArgsConstructor
@RequestMapping("/api/sse")
public class SseController {

    private final SseFacade sseFacade;

    @GetMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe(
        @AuthenticationPrincipal(expression = "userDto.id()") UUID receiverId,
        @RequestParam(value = "lastEventId", required = false) UUID lastEventId,
        @RequestHeader(value = "Last-Event-ID", required = false) UUID lastEventIdHeader
    ) {
        UUID resolvedLastEventId = lastEventId != null ? lastEventId : lastEventIdHeader;
        return sseFacade.connect(receiverId, resolvedLastEventId);
    }
}
