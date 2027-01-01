package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.security.DiscodeitUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;

@Tag(name = "SSE", description = "실시간 이벤트 구독 API")
public interface SseApi {
    @Operation(summary = "SSE 연결" , description = "text/event-stream으로 서버 이벤트를 구독한다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "SSE 연결 성공"),
            @ApiResponse(responseCode = "401", description = "인증되지 않은 요청")
    })
    SseEmitter connect(
            @Parameter(hidden = true)DiscodeitUserDetails principal,
            @Parameter(description = "마지막으로 받은 이벤트 ID(재연결 시 브라우저가 자동으로 보냄)")UUID lastEventId
            );
}
