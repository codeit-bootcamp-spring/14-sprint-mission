package com.sprint.mission.discodeit.auth.adapter.api.response;

import com.sprint.mission.discodeit.user.application.dto.UserDto;

public record JwtDto(
    UserDto userDto,
    String accessToken
) {

}
