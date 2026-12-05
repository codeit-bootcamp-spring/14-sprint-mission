package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.UserRoleUpdateRequest;
import com.sprint.mission.discodeit.security.DiscodeitUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;

@Tag(name = "Auth", description = "인증 API")
public interface AuthApi {
    @Operation(summary = "CSRF 토큰 발급")
    @ApiResponse(responseCode = "203", description = "CSRF 토큰 발급 성공 (쿠키 XSRF-TOKEN)")
    ResponseEntity<Void> getCsrfToken(@Parameter(hidden = true) CsrfToken csrfToken);

    @Operation(summary = "세션 정보로 현재 사용자 조회")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "조회 성공",
                    content = @Content(schema = @Schema(implementation = UserDto.class))),
            @ApiResponse(responseCode = "401", description = "로그인하지 않음")
    })
    ResponseEntity<UserDto> me(@Parameter(hidden = true)DiscodeitUserDetails userDetails);

    @Operation(summary = "사용자 권한 수정 (ADMIN 전용)")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "권한 수정 성공",
    content = @Content(schema = @Schema(implementation = UserDto.class))),
            @ApiResponse(responseCode = "403", description = "ADMIN 권한 없음"),
            @ApiResponse(responseCode = "404", description = "사용자를 찾을 수 없음")
    })
    ResponseEntity<UserDto> updateRole(@Parameter(hidden = true)DiscodeitUserDetails userDetails,
                                       @Parameter(description = "권한 수정 정보")UserRoleUpdateRequest request);
} 