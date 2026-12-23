package com.sprint.mission.discodeit.auth.security.jwt;

import static org.assertj.core.api.Assertions.*;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.sprint.mission.discodeit.auth.security.DiscodeitUserDetails;
import com.sprint.mission.discodeit.user.domain.Role;
import com.sprint.mission.discodeit.user.dto.UserDto;

class JwtTokenProviderTest {

    private static final String SECRET = "test-secret-key-for-jwt-must-be-32-bytes-long!!";
    private static final long ACCESS_MS = 30 * 60 * 1000L;
    private static final long REFRESH_MS = 7 * 24 * 60 * 60 * 1000L;

    private JwtTokenProvider provider(String secret, long accessMs, long refreshMs) throws Exception {
        return new JwtTokenProvider(secret, accessMs, refreshMs);
    }

    private DiscodeitUserDetails user(String username) {
        UserDto userDto = new UserDto(UUID.randomUUID(), username, username + "@test.com", null, true, Role.USER);
        return new DiscodeitUserDetails(userDto, "encoded-password");
    }

    @Nested
    @DisplayName("발급")
    class Generate {

        @Test
        @DisplayName("성공 - 액세스 토큰은 헤더.내용.서명 3조각이고 검사를 통과한다")
        void generateAccessToken_success() throws Exception {
            JwtTokenProvider provider = provider(SECRET, ACCESS_MS, REFRESH_MS);

            String token = provider.generateAccessToken(user("kim"));

            assertThat(token.split("\\.")).hasSize(3);
            assertThat(provider.validate(token)).isTrue();
            assertThat(provider.getUsername(token)).isEqualTo("kim");
        }

        @Test
        @DisplayName("성공 - 리프레시 토큰도 검사를 통과하고, 액세스 토큰과 서로 다르다")
        void generateRefreshToken_success() throws Exception {
            JwtTokenProvider provider = provider(SECRET, ACCESS_MS, REFRESH_MS);
            DiscodeitUserDetails kim = user("kim");

            String access = provider.generateAccessToken(kim);
            String refresh = provider.generateRefreshToken(kim);

            assertThat(provider.validate(refresh)).isTrue();
            assertThat(provider.getUsername(refresh)).isEqualTo("kim");
            assertThat(refresh).isNotEqualTo(access);
        }

        @Test
        @DisplayName("성공 - 같은 사용자에게 두 번 발급해도 매번 다른 토큰이다")
        void generate_uniqueEachTime() throws Exception {
            JwtTokenProvider provider = provider(SECRET, ACCESS_MS, REFRESH_MS);
            DiscodeitUserDetails kim = user("kim");

            assertThat(provider.generateAccessToken(kim)).isNotEqualTo(provider.generateAccessToken(kim));
        }
    }

    @Nested
    @DisplayName("유효성 검사")
    class Validate {

        @Test
        @DisplayName("실패 - 내용을 조작한 토큰은 통과하지 못한다")
        void validate_tampered_fail() throws Exception {
            JwtTokenProvider provider = provider(SECRET, ACCESS_MS, REFRESH_MS);
            String kimToken = provider.generateAccessToken(user("kim"));
            String leeToken = provider.generateAccessToken(user("lee"));

            // lee의 내용에 kim의 서명을 붙인다
            String[] kim = kimToken.split("\\.");
            String[] lee = leeToken.split("\\.");
            String tampered = lee[0] + "." + lee[1] + "." + kim[2];

            assertThat(provider.validate(tampered)).isFalse();
        }

        @Test
        @DisplayName("실패 - 다른 비밀키로 서명한 토큰은 통과하지 못한다")
        void validate_otherSecret_fail() throws Exception {
            JwtTokenProvider provider = provider(SECRET, ACCESS_MS, REFRESH_MS);
            JwtTokenProvider attacker = provider("attacker-secret-key-is-also-32-bytes-long!!!", ACCESS_MS, REFRESH_MS);

            String forged = attacker.generateAccessToken(user("kim"));

            assertThat(provider.validate(forged)).isFalse();
        }

        @Test
        @DisplayName("실패 - 만료된 토큰은 통과하지 못한다")
        void validate_expired_fail() throws Exception {
            // 만료 시간을 과거로 준다
            JwtTokenProvider provider = provider(SECRET, -1000L, -1000L);

            assertThat(provider.validate(provider.generateAccessToken(user("kim")))).isFalse();
            assertThat(provider.validate(provider.generateRefreshToken(user("kim")))).isFalse();
        }

        @Test
        @DisplayName("실패 - 토큰 형식이 아니면 통과하지 못한다")
        void validate_garbage_fail() throws Exception {
            JwtTokenProvider provider = provider(SECRET, ACCESS_MS, REFRESH_MS);

            assertThat(provider.validate("not-a-token")).isFalse();
            assertThat(provider.validate("")).isFalse();
        }
    }

    @Nested
    @DisplayName("갱신")
    class Refresh {

        @Test
        @DisplayName("성공 - 유효한 리프레시 토큰에서 사용자를 꺼내 새 액세스 토큰을 발급한다")
        void refresh_success() throws Exception {
            JwtTokenProvider provider = provider(SECRET, ACCESS_MS, REFRESH_MS);
            String refresh = provider.generateRefreshToken(user("kim"));

            assertThat(provider.validate(refresh)).isTrue();
            String newAccess = provider.generateAccessToken(user(provider.getUsername(refresh)));

            assertThat(provider.validate(newAccess)).isTrue();
            assertThat(provider.getUsername(newAccess)).isEqualTo("kim");
        }
    }
}
