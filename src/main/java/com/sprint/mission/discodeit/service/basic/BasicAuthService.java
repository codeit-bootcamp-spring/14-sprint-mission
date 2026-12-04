package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.auth.UserRoleUpdateRequest;
import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.auth.InvalidRefreshTokenException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.security.JwtInformation;
import com.sprint.mission.discodeit.security.JwtRegistry;
import com.sprint.mission.discodeit.security.JwtTokenProvider;
import com.sprint.mission.discodeit.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicAuthService implements AuthService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final JwtTokenProvider jwtTokenProvider;
    private final JwtRegistry jwtRegistry;

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    @Override
    public UserDto updateRole(UserRoleUpdateRequest request) {
        User user = userRepository.findById(request.userId())
            .orElseThrow(() -> new UserNotFoundException(request.userId()));
        user.updateRole(request.newRole());
        jwtRegistry.invalidateJwtInformationByUserId(user.getId());
        log.info("권한 수정 완료: userId={}, role={}", user.getId(), user.getRole());
        return userMapper.toDto(user);
    }

    @Transactional(readOnly = true)
    @Override
    public JwtInformation refresh(String refreshToken) {
        if (refreshToken == null || !jwtTokenProvider.isValidRefreshToken(refreshToken)
            || !jwtRegistry.hasActiveJwtInformationByRefreshToken(refreshToken)) {
            throw new InvalidRefreshTokenException();
        }
        UserDto userDto = userRepository.findById(jwtTokenProvider.getUserId(refreshToken))
            .map(userMapper::toDto)
            .orElseThrow(InvalidRefreshTokenException::new);
        JwtInformation jwtInformation = new JwtInformation(
            userDto,
            jwtTokenProvider.createAccessToken(userDto.id()),
            jwtTokenProvider.createRefreshToken(userDto.id()));
        jwtRegistry.rotateJwtInformation(refreshToken, jwtInformation);
        return jwtInformation;
    }
}
