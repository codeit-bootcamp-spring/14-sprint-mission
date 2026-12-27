package com.sprint.mission.discodeit.common.sse;

import com.sprint.mission.discodeit.auth.adapter.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Controller
@RequiredArgsConstructor
public class SseController {

  private final SseService sseService;

  @GetMapping(value = SseConstants.ENDPOINT, produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter connect(
      @AuthenticationPrincipal CustomUserDetails principal
  ) {
    return sseService.connect(principal.getUserId());
  }
}
