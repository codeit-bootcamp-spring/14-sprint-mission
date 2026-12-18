package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.jwt.JwtDto;
import com.sprint.mission.discodeit.dto.jwt.TokenRefreshResult;
import com.sprint.mission.discodeit.dto.user.UserResponseDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exception.auth.InvalidRefreshTokenException;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.security.jwt.JwtInformation;
import com.sprint.mission.discodeit.security.jwt.JwtRegistry;
import com.sprint.mission.discodeit.security.jwt.JwtTokenProvider;
import com.sprint.mission.discodeit.security.jwt.TokenValidation;
import com.sprint.mission.discodeit.service.IService.AuthService;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BasicAuthService implements AuthService {

    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;
    private final UserStatusRepository userStatusRepository;
    private final JwtRegistry jwtRegistry;

    @Override
    @Transactional(readOnly = true)
    public TokenRefreshResult refresh(String refreshToken) {

        TokenValidation result = refreshToken == null ? null : jwtTokenProvider.validateToken(refreshToken);
        if (result == null || !result.isValid() || !result.isRefreshToken()) {
            throw new InvalidRefreshTokenException();   // → 401
        }


        UUID userId = result.userId();
        User user = userRepository.findById(userId)
            .orElseThrow(InvalidRefreshTokenException::new);

        //새 토큰 둘 다 발급 (Rotation)
        String newAccessToken = jwtTokenProvider.generateAccessToken(
            user.getId(), user.getUsername(), user.getRole());
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(user.getId());
        boolean rotated = jwtRegistry.rotateJwtInformation(
            refreshToken,
            new JwtInformation(user.getId(), newAccessToken, newRefreshToken));
        if (!rotated) {
            throw new InvalidRefreshTokenException();
        }

        boolean online = jwtRegistry.hasActiveJwtInformationByUserId(user.getId());
        UserResponseDto userDto = UserResponseDto.from(user, online);
        return new TokenRefreshResult(new JwtDto(userDto, newAccessToken), newRefreshToken);
    }
}