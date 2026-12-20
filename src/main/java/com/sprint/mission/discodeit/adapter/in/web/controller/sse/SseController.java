package com.sprint.mission.discodeit.adapter.in.web.controller.sse;

import com.sprint.mission.discodeit.adapter.in.web.common.security.principal.CustomUserDetails;
import com.sprint.mission.discodeit.adapter.in.web.common.sse.SseService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class SseController {

    private final SseService sseService;

    @GetMapping(value = "/api/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter connect(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(name = "lastEventId", required = false) UUID lastEventId
    ) {
        return sseService.connect(userDetails.getUserId(), lastEventId);
    }
}
