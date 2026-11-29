package com.sprint.mission.discodeit.adapter.in.web.controller.auth;

import com.sprint.mission.discodeit.adapter.in.web.controller.user.dto.UserDto;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.JwtResult;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserResult;

public record JwtDto(UserDto userDto,
                     String accessToken) {

    public static JwtDto of(UserResult user,
                            String accessToken) {
        return new JwtDto(
                UserDto.from(user),
                accessToken
        );
    }

    public static JwtDto from(JwtResult jwt) {
        return new JwtDto(
                UserDto.from(jwt.user()),
                jwt.accessToken()
        );
    }
}
