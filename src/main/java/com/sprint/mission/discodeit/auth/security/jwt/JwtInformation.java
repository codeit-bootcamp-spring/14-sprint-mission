package com.sprint.mission.discodeit.auth.security.jwt;

import com.sprint.mission.discodeit.user.dto.UserDto;

public record JwtInformation(UserDto userDto, String accessToken, String refreshToken) {
}
