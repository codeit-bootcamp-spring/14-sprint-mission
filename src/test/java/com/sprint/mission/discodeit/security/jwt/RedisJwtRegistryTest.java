package com.sprint.mission.discodeit.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;

import com.sprint.mission.discodeit.dto.data.JwtInformation;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.entity.Role;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class RedisJwtRegistryTest {

    @Autowired
    private JwtRegistry jwtRegistry;

    private UserDto newUser() {
        return new UserDto(UUID.randomUUID(), "user", "user@test.com", null, false, Role.USER);
    }

    private JwtInformation newJwtInformation(UserDto user) {
        return new JwtInformation(user, "access-" + UUID.randomUUID(), "refresh-" + UUID.randomUUID());
    }

    @Test
    @DisplayName("등록한 토큰 정보는 Redis에서 조회된다")
    void register() {
        UserDto user = newUser();
        JwtInformation info = newJwtInformation(user);

        jwtRegistry.registerJwtInformation(info);

        assertThat(jwtRegistry.hasActiveJwtInformationByUserId(user.id())).isTrue();
        assertThat(jwtRegistry.hasActiveJwtInformationByAccessToken(info.getAccessToken())).isTrue();
        assertThat(jwtRegistry.hasActiveJwtInformationByRefreshToken(info.getRefreshToken())).isTrue();
    }

    @Test
    @DisplayName("최대 활성 개수(1)를 넘으면 가장 오래된 토큰이 무효화된다")
    void registerOverMax() {
        UserDto user = newUser();
        JwtInformation first = newJwtInformation(user);
        JwtInformation second = newJwtInformation(user);

        jwtRegistry.registerJwtInformation(first);
        jwtRegistry.registerJwtInformation(second);

        assertThat(jwtRegistry.hasActiveJwtInformationByAccessToken(first.getAccessToken())).isFalse();
        assertThat(jwtRegistry.hasActiveJwtInformationByAccessToken(second.getAccessToken())).isTrue();
    }

    @Test
    @DisplayName("사용자 토큰을 무효화하면 모든 토큰이 조회되지 않는다")
    void invalidate() {
        UserDto user = newUser();
        JwtInformation info = newJwtInformation(user);
        jwtRegistry.registerJwtInformation(info);

        jwtRegistry.invalidateJwtInformationByUserId(user.id());

        assertThat(jwtRegistry.hasActiveJwtInformationByUserId(user.id())).isFalse();
        assertThat(jwtRegistry.hasActiveJwtInformationByAccessToken(info.getAccessToken())).isFalse();
        assertThat(jwtRegistry.hasActiveJwtInformationByRefreshToken(info.getRefreshToken())).isFalse();
    }

    @Test
    @DisplayName("토큰을 회전하면 이전 토큰은 무효, 새 토큰은 유효하다")
    void rotate() {
        UserDto user = newUser();
        JwtInformation old = newJwtInformation(user);
        jwtRegistry.registerJwtInformation(old);
        String oldAccessToken = old.getAccessToken();
        String oldRefreshToken = old.getRefreshToken();
        JwtInformation renewed = newJwtInformation(user);

        jwtRegistry.rotateJwtInformation(oldRefreshToken, renewed);

        assertThat(jwtRegistry.hasActiveJwtInformationByAccessToken(oldAccessToken)).isFalse();
        assertThat(jwtRegistry.hasActiveJwtInformationByRefreshToken(oldRefreshToken)).isFalse();
        assertThat(jwtRegistry.hasActiveJwtInformationByAccessToken(renewed.getAccessToken())).isTrue();
        assertThat(jwtRegistry.hasActiveJwtInformationByRefreshToken(renewed.getRefreshToken())).isTrue();
    }

    @Test
    @DisplayName("검증에 실패하는 토큰은 만료 정리 시 제거된다")
    void clearExpired() {
        UserDto user = newUser();
        jwtRegistry.registerJwtInformation(newJwtInformation(user)); // 서명 없는 가짜 토큰이라 검증 실패

        jwtRegistry.clearExpiredJwtInformation();

        assertThat(jwtRegistry.hasActiveJwtInformationByUserId(user.id())).isFalse();
    }
}