package com.sprint.mission.discodeit.auth.application.provided;

import com.sprint.mission.discodeit.auth.application.dto.JwtInformation;
import java.util.UUID;

public interface JwtRegistry {

  void registerJwtInformation(JwtInformation information);

  void invalidateJwtInformationByUserId(UUID userId);

  void invalidateJwtInformationByRefreshToken(String refreshToken);

  boolean hasActiveJwtInformationByUserId(UUID userId);

  boolean hasActiveJwtInformationByRefreshToken(String refreshToken);

  boolean hasActiveJwtInformationByAccessToken(UUID userId, String accessToken);

  boolean rotateJwtInformation(String refreshToken, JwtInformation newInformation);

  void clearExpiredJwtInformation();
}
