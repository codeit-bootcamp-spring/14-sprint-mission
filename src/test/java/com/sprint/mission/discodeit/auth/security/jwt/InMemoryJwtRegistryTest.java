package com.sprint.mission.discodeit.auth.security.jwt;

import static org.assertj.core.api.Assertions.*;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.sprint.mission.discodeit.auth.security.DiscodeitUserDetails;
import com.sprint.mission.discodeit.user.domain.Role;
import com.sprint.mission.discodeit.user.dto.UserDto;

class InMemoryJwtRegistryTest {

    private static final String SECRET = "test-secret-key-for-jwt-must-be-32-bytes-long!!";

    private JwtTokenProvider provider;
    private JwtTokenProvider expiredProvider;
    private InMemoryJwtRegistry registry;

    @BeforeEach
    void setUp() throws Exception {
        provider = new JwtTokenProvider(SECRET, 30 * 60 * 1000L, 7 * 24 * 60 * 60 * 1000L);
        // 같은 비밀키로 서명하되 발급하자마자 만료된 토큰을 만든다
        expiredProvider = new JwtTokenProvider(SECRET, -1000L, -1000L);
        registry = new InMemoryJwtRegistry(provider);
    }

    private UserDto user(String username) {
        return new UserDto(UUID.randomUUID(), username, username + "@test.com", null, false, Role.USER);
    }

    private JwtInformation issue(JwtTokenProvider tokenProvider, UserDto userDto) {
        DiscodeitUserDetails details = new DiscodeitUserDetails(userDto, "encoded-password");
        return new JwtInformation(userDto,
            tokenProvider.generateAccessToken(details), tokenProvider.generateRefreshToken(details));
    }

    @Nested
    @DisplayName("registerJwtInformation")
    class Register {

        @Test
        @DisplayName("성공 - 등록하면 userId, 액세스 토큰, 리프레시 토큰 모두로 찾을 수 있다")
        void register_success() {
            UserDto kim = user("kim");
            JwtInformation info = issue(provider, kim);

            registry.registerJwtInformation(info);

            assertThat(registry.hasActiveJwtInformationByUserId(kim.id())).isTrue();
            assertThat(registry.hasActiveJwtInformationByAccessToken(info.accessToken())).isTrue();
            assertThat(registry.hasActiveJwtInformationByRefreshToken(info.refreshToken())).isTrue();
        }

        @Test
        @DisplayName("성공 - 같은 사용자가 다시 로그인하면 기존 토큰은 무효가 된다 (최대 동시 로그인 1)")
        void register_kicksOutOldLogin() {
            UserDto kim = user("kim");
            JwtInformation first = issue(provider, kim);
            JwtInformation second = issue(provider, kim);

            registry.registerJwtInformation(first);
            registry.registerJwtInformation(second);

            assertThat(registry.hasActiveJwtInformationByAccessToken(first.accessToken())).isFalse();
            assertThat(registry.hasActiveJwtInformationByRefreshToken(first.refreshToken())).isFalse();
            assertThat(registry.hasActiveJwtInformationByAccessToken(second.accessToken())).isTrue();
            assertThat(registry.hasActiveJwtInformationByRefreshToken(second.refreshToken())).isTrue();
            assertThat(registry.hasActiveJwtInformationByUserId(kim.id())).isTrue();
        }

        @Test
        @DisplayName("성공 - 다른 사용자의 로그인은 서로 영향을 주지 않는다")
        void register_usersAreIndependent() {
            JwtInformation kim = issue(provider, user("kim"));
            JwtInformation lee = issue(provider, user("lee"));

            registry.registerJwtInformation(kim);
            registry.registerJwtInformation(lee);

            assertThat(registry.hasActiveJwtInformationByAccessToken(kim.accessToken())).isTrue();
            assertThat(registry.hasActiveJwtInformationByAccessToken(lee.accessToken())).isTrue();
        }
    }

    @Nested
    @DisplayName("hasActiveJwtInformationBy*")
    class HasActive {

        @Test
        @DisplayName("등록된 적 없는 사용자나 토큰은 false")
        void unknown_false() {
            JwtInformation notRegistered = issue(provider, user("ghost"));

            assertThat(registry.hasActiveJwtInformationByUserId(UUID.randomUUID())).isFalse();
            assertThat(registry.hasActiveJwtInformationByAccessToken(notRegistered.accessToken())).isFalse();
            assertThat(registry.hasActiveJwtInformationByRefreshToken(notRegistered.refreshToken())).isFalse();
        }

        @Test
        @DisplayName("액세스 토큰과 리프레시 토큰을 서로 바꿔 넣으면 false")
        void swappedTokenType_false() {
            JwtInformation info = issue(provider, user("kim"));
            registry.registerJwtInformation(info);

            assertThat(registry.hasActiveJwtInformationByAccessToken(info.refreshToken())).isFalse();
            assertThat(registry.hasActiveJwtInformationByRefreshToken(info.accessToken())).isFalse();
        }
    }

    @Nested
    @DisplayName("invalidateJwtInformationByUserId")
    class Invalidate {

        @Test
        @DisplayName("성공 - 해당 사용자의 토큰만 모두 사라진다")
        void invalidate_success() {
            UserDto kim = user("kim");
            JwtInformation kimInfo = issue(provider, kim);
            JwtInformation leeInfo = issue(provider, user("lee"));
            registry.registerJwtInformation(kimInfo);
            registry.registerJwtInformation(leeInfo);

            registry.invalidateJwtInformationByUserId(kim.id());

            assertThat(registry.hasActiveJwtInformationByUserId(kim.id())).isFalse();
            assertThat(registry.hasActiveJwtInformationByAccessToken(kimInfo.accessToken())).isFalse();
            assertThat(registry.hasActiveJwtInformationByRefreshToken(kimInfo.refreshToken())).isFalse();
            assertThat(registry.hasActiveJwtInformationByAccessToken(leeInfo.accessToken())).isTrue();
        }

        @Test
        @DisplayName("성공(경계) - 등록된 적 없는 사용자를 무효화해도 예외가 없다")
        void invalidate_unknownUser() {
            assertThatCode(() -> registry.invalidateJwtInformationByUserId(UUID.randomUUID()))
                .doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("rotateJwtInformation")
    class Rotate {

        @Test
        @DisplayName("성공 - 헌 토큰은 무효가 되고 새 토큰만 유효하다")
        void rotate_success() {
            UserDto kim = user("kim");
            JwtInformation old = issue(provider, kim);
            JwtInformation rotated = issue(provider, kim);
            registry.registerJwtInformation(old);

            registry.rotateJwtInformation(old.refreshToken(), rotated);

            assertThat(registry.hasActiveJwtInformationByRefreshToken(old.refreshToken())).isFalse();
            assertThat(registry.hasActiveJwtInformationByAccessToken(old.accessToken())).isFalse();
            assertThat(registry.hasActiveJwtInformationByRefreshToken(rotated.refreshToken())).isTrue();
            assertThat(registry.hasActiveJwtInformationByAccessToken(rotated.accessToken())).isTrue();
            assertThat(registry.hasActiveJwtInformationByUserId(kim.id())).isTrue();
        }
    }

    @Nested
    @DisplayName("clearExpiredJwtInformation")
    class ClearExpired {

        @Test
        @DisplayName("성공 - 리프레시 토큰이 만료된 정보만 지운다")
        void clearExpired_success() {
            UserDto kim = user("kim");
            UserDto lee = user("lee");
            JwtInformation expired = issue(expiredProvider, kim);
            JwtInformation alive = issue(provider, lee);
            registry.registerJwtInformation(expired);
            registry.registerJwtInformation(alive);

            registry.clearExpiredJwtInformation();

            assertThat(registry.hasActiveJwtInformationByUserId(kim.id())).isFalse();
            assertThat(registry.hasActiveJwtInformationByRefreshToken(expired.refreshToken())).isFalse();
            assertThat(registry.hasActiveJwtInformationByUserId(lee.id())).isTrue();
            assertThat(registry.hasActiveJwtInformationByAccessToken(alive.accessToken())).isTrue();
        }
    }
}
