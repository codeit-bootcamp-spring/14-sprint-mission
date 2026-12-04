package com.sprint.mission.discodeit.security;

import com.sprint.mission.discodeit.dto.user.UserDto;

public record JwtInformation(
    UserDto userDto,
    String accessToken,
    String refreshToken
) {
}
