package com.sprint.mission.discodeit.auth.application.dto;

import com.sprint.mission.discodeit.user.application.dto.UserDto;

public record JwtInformation(
    UserDto userDto,
    String accessToken,
    String refreshToken
) {

  public JwtInformation rotate(String newAccessToken, String newRefreshToken) {
    return new JwtInformation(userDto, newAccessToken, newRefreshToken);
  }
}
