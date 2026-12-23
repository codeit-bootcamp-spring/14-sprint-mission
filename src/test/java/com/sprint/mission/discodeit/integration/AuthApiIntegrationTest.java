package com.sprint.mission.discodeit.integration;

import com.jayway.jsonpath.JsonPath;
import com.sprint.mission.discodeit.auth.security.DiscodeitUserDetails;
import com.sprint.mission.discodeit.auth.security.jwt.JwtTokenProvider;
import com.sprint.mission.discodeit.user.domain.Role;
import com.sprint.mission.discodeit.user.dto.UserDto;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;
import org.springframework.scheduling.config.FixedDelayTask;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("인증 API 통합 테스트")
class AuthApiIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Nested
    @DisplayName("로그인 POST /api/auth/login")
    class Login {

        @Test
        @DisplayName("성공 - 200 JwtDto(userDto + accessToken)를 응답하고 리프레시 토큰은 쿠키에 담는다")
        void login_success() throws Exception {
            createUser("kim");

            MvcResult result = mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                            .param("username", "kim")
                            .param("password", "password1234")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.userDto.username").value("kim"))
                    .andExpect(jsonPath("$.userDto.password").doesNotExist())
                    .andExpect(jsonPath("$.accessToken").isNotEmpty())
                    // 리프레시 토큰은 Body에 없고 쿠키에만 있다
                    .andExpect(jsonPath("$.refreshToken").doesNotExist())
                    .andExpect(cookie().exists("REFRESH_TOKEN"))
                    .andExpect(cookie().httpOnly("REFRESH_TOKEN", true))
                    .andReturn();

            // 발급된 두 토큰 모두 JwtTokenProvider의 검사를 통과하고, 주인은 kim이다
            String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
            String accessToken = JsonPath.read(body, "$.accessToken");
            Cookie refreshCookie = result.getResponse().getCookie("REFRESH_TOKEN");

            assertThat(jwtTokenProvider.validate(accessToken)).isTrue();
            assertThat(jwtTokenProvider.getUsername(accessToken)).isEqualTo("kim");
            assertThat(refreshCookie).isNotNull();
            assertThat(jwtTokenProvider.validate(refreshCookie.getValue())).isTrue();
            assertThat(jwtTokenProvider.getUsername(refreshCookie.getValue())).isEqualTo("kim");
            assertThat(refreshCookie.getValue()).isNotEqualTo(accessToken);
        }

        @Test
        @DisplayName("성공 - 세션을 만들지 않는다 (STATELESS)")
        void login_stateless() throws Exception {
            createUser("kim");

            MvcResult result = mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                            .param("username", "kim")
                            .param("password", "password1234")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(cookie().doesNotExist("JSESSIONID"))
                    .andReturn();

            assertThat(result.getRequest().getSession(false)).isNull();
        }

        @Test
        @DisplayName("실패 - 비밀번호가 틀리면 401이고 토큰을 주지 않는다")
        void login_wrongPassword_fail() throws Exception {
            createUser("kim");

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                            .param("username", "kim")
                            .param("password", "wrong-password")
                            .with(csrf()))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.accessToken").doesNotExist())
                    .andExpect(cookie().doesNotExist("REFRESH_TOKEN"));
        }
    }

    /**
     * 공통 설정의 @WithMockUser를 anonymous()로 끄고, 오직 Authorization 헤더의 토큰으로만 인증되는지 본다.
     */
    @Nested
    @DisplayName("액세스 토큰 인증 (JwtAuthenticationFilter)")
    class TokenAuthentication {

        @Value("${discodeit.jwt.secret}")
        private String secret;

        private String loginAndGetAccessToken(String username) throws Exception {
            MvcResult result = mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                            .param("username", username)
                            .param("password", "password1234")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andReturn();
            return JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.accessToken");
        }

        @Test
        @DisplayName("성공 - 로그인으로 받은 액세스 토큰을 Bearer로 보내면 인증된다")
        void bearerToken_success() throws Exception {
            createUser("kim");
            String accessToken = loginAndGetAccessToken("kim");

            mockMvc.perform(get("/api/users")
                            .with(anonymous())
                            .header("Authorization", "Bearer " + accessToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].username").value("kim"));
        }

        @Test
        @DisplayName("성공 - 토큰의 주인으로 인증된다 (본인만 수정 가능한 API를 토큰으로 호출)")
        void bearerToken_principalIsOwner() throws Exception {
            UUID kimId = createUser("kim");
            UUID leeId = createUser("lee");
            String kimToken = loginAndGetAccessToken("kim");

            mockMvc.perform(delete("/api/users/{userId}", leeId)
                            .with(anonymous())
                            .with(csrf())
                            .header("Authorization", "Bearer " + kimToken))
                    .andExpect(status().isForbidden());

            mockMvc.perform(delete("/api/users/{userId}", kimId)
                            .with(anonymous())
                            .with(csrf())
                            .header("Authorization", "Bearer " + kimToken))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("실패 - 토큰이 없으면 401")
        void noToken_fail() throws Exception {
            mockMvc.perform(get("/api/users").with(anonymous()))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("실패 - Bearer 접두사가 없으면 인증을 시도하지 않는다 (401)")
        void noBearerPrefix_fail() throws Exception {
            createUser("kim");
            String accessToken = loginAndGetAccessToken("kim");

            mockMvc.perform(get("/api/users")
                            .with(anonymous())
                            .header("Authorization", accessToken))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("실패 - 조작된 토큰이면 401")
        void tamperedToken_fail() throws Exception {
            createUser("kim");
            createUser("lee");
            String[] kim = loginAndGetAccessToken("kim").split("\\.");
            String[] lee = loginAndGetAccessToken("lee").split("\\.");

            // lee의 내용에 kim의 서명을 붙인다
            mockMvc.perform(get("/api/users")
                            .with(anonymous())
                            .header("Authorization", "Bearer " + lee[0] + "." + lee[1] + "." + kim[2]))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("실패 - 만료된 토큰이면 401")
        void expiredToken_fail() throws Exception {
            UUID kimId = createUser("kim");
            // 같은 비밀키로 서명하되 만료 시간을 과거로 준다
            JwtTokenProvider expiredProvider = new JwtTokenProvider(secret, -1000L, -1000L);
            String expired = expiredProvider.generateAccessToken(new DiscodeitUserDetails(
                    new UserDto(kimId, "kim", "kim@test.com", null, false, Role.USER), "password1234"));

            mockMvc.perform(get("/api/users")
                            .with(anonymous())
                            .header("Authorization", "Bearer " + expired))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("실패 - 토큰은 유효하지만 탈퇴한 사용자면 401 (500이 아니다)")
        void deletedUser_fail() throws Exception {
            String ghostToken = jwtTokenProvider.generateAccessToken(new DiscodeitUserDetails(
                    new UserDto(UUID.randomUUID(), "ghost", "ghost@test.com", null, false, Role.USER), "password1234"));

            mockMvc.perform(get("/api/users")
                            .with(anonymous())
                            .header("Authorization", "Bearer " + ghostToken))
                    .andExpect(status().isUnauthorized());
        }
    }

    /**
     * 액세스 토큰 없이(anonymous) 쿠키의 리프레시 토큰만으로 재발급되는지 본다.
     */
    @Nested
    @DisplayName("재발급 POST /api/auth/refresh")
    class Refresh {

        @Value("${discodeit.jwt.secret}")
        private String secret;

        private MvcResult login(String username) throws Exception {
            return mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                            .param("username", username)
                            .param("password", "password1234")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andReturn();
        }

        private DiscodeitUserDetails userDetails(UUID id, String username) {
            return new DiscodeitUserDetails(
                    new UserDto(id, username, username + "@test.com", null, false, Role.USER), "password1234");
        }

        @Test
        @DisplayName("성공 - 액세스 토큰 없이 쿠키의 리프레시 토큰만으로 200 JwtDto를 받는다")
        void refresh_success() throws Exception {
            createUser("kim");
            Cookie refreshCookie = login("kim").getResponse().getCookie("REFRESH_TOKEN");

            MvcResult result = mockMvc.perform(post("/api/auth/refresh")
                            .with(anonymous())
                            .with(csrf())
                            .cookie(refreshCookie))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.userDto.username").value("kim"))
                    .andExpect(jsonPath("$.userDto.password").doesNotExist())
                    .andExpect(jsonPath("$.accessToken").isNotEmpty())
                    .andExpect(jsonPath("$.refreshToken").doesNotExist())
                    .andReturn();

            // 새 액세스 토큰으로 실제 API를 호출할 수 있다
            String newAccessToken = JsonPath.read(
                    result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.accessToken");
            mockMvc.perform(get("/api/users")
                            .with(anonymous())
                            .header("Authorization", "Bearer " + newAccessToken))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("성공 - Rotation: 리프레시 토큰도 새것으로 바뀌어 쿠키에 담긴다")
        void refresh_rotation() throws Exception {
            createUser("kim");
            Cookie oldCookie = login("kim").getResponse().getCookie("REFRESH_TOKEN");

            MvcResult result = mockMvc.perform(post("/api/auth/refresh")
                            .with(anonymous())
                            .with(csrf())
                            .cookie(oldCookie))
                    .andExpect(status().isOk())
                    .andExpect(cookie().exists("REFRESH_TOKEN"))
                    .andExpect(cookie().httpOnly("REFRESH_TOKEN", true))
                    .andReturn();

            Cookie newCookie = result.getResponse().getCookie("REFRESH_TOKEN");
            assertThat(newCookie).isNotNull();
            assertThat(newCookie.getValue()).isNotEqualTo(oldCookie.getValue());
            assertThat(jwtTokenProvider.validateRefreshToken(newCookie.getValue())).isTrue();

            // 새 리프레시 토큰으로 다시 재발급받을 수 있다
            mockMvc.perform(post("/api/auth/refresh")
                            .with(anonymous())
                            .with(csrf())
                            .cookie(newCookie))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("실패 - 쿠키가 없으면 401 ErrorResponse")
        void refresh_noCookie_fail() throws Exception {
            mockMvc.perform(post("/api/auth/refresh")
                            .with(anonymous())
                            .with(csrf()))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_TOKEN"))
                    .andExpect(cookie().doesNotExist("REFRESH_TOKEN"));
        }

        @Test
        @DisplayName("실패 - 조작된 리프레시 토큰이면 401")
        void refresh_tampered_fail() throws Exception {
            createUser("kim");
            createUser("lee");
            String[] kim = login("kim").getResponse().getCookie("REFRESH_TOKEN").getValue().split("\\.");
            String[] lee = login("lee").getResponse().getCookie("REFRESH_TOKEN").getValue().split("\\.");

            mockMvc.perform(post("/api/auth/refresh")
                            .with(anonymous())
                            .with(csrf())
                            .cookie(new Cookie("REFRESH_TOKEN", lee[0] + "." + lee[1] + "." + kim[2])))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
        }

        @Test
        @DisplayName("실패 - 만료된 리프레시 토큰이면 401")
        void refresh_expired_fail() throws Exception {
            UUID kimId = createUser("kim");
            JwtTokenProvider expiredProvider = new JwtTokenProvider(secret, -1000L, -1000L);
            String expired = expiredProvider.generateRefreshToken(userDetails(kimId, "kim"));

            mockMvc.perform(post("/api/auth/refresh")
                            .with(anonymous())
                            .with(csrf())
                            .cookie(new Cookie("REFRESH_TOKEN", expired)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
        }

        @Test
        @DisplayName("실패 - 액세스 토큰을 쿠키에 넣어 재발급받을 수 없다 (401)")
        void refresh_withAccessToken_fail() throws Exception {
            createUser("kim");
            String accessToken = JsonPath.read(
                    login("kim").getResponse().getContentAsString(StandardCharsets.UTF_8), "$.accessToken");

            mockMvc.perform(post("/api/auth/refresh")
                            .with(anonymous())
                            .with(csrf())
                            .cookie(new Cookie("REFRESH_TOKEN", accessToken)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
        }

        @Test
        @DisplayName("실패 - 리프레시 토큰은 유효하지만 탈퇴한 사용자면 401")
        void refresh_deletedUser_fail() throws Exception {
            String ghostRefresh = jwtTokenProvider.generateRefreshToken(userDetails(UUID.randomUUID(), "ghost"));

            mockMvc.perform(post("/api/auth/refresh")
                            .with(anonymous())
                            .with(csrf())
                            .cookie(new Cookie("REFRESH_TOKEN", ghostRefresh)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
        }
    }

    @Nested
    @DisplayName("로그아웃 POST /api/auth/logout")
    class Logout {

        @Test
        @DisplayName("성공 - 204이고 REFRESH_TOKEN 쿠키를 삭제한다 (빈 값, 수명 0, 만들 때와 같은 경로)")
        void logout_success() throws Exception {
            createUser("kim");
            MvcResult login = mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                            .param("username", "kim")
                            .param("password", "password1234")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andReturn();
            Cookie loginCookie = login.getResponse().getCookie("REFRESH_TOKEN");
            String accessToken = JsonPath.read(
                    login.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.accessToken");

            MvcResult result = mockMvc.perform(post("/api/auth/logout")
                            .with(anonymous())
                            .with(csrf())
                            .header("Authorization", "Bearer " + accessToken)
                            .cookie(loginCookie))
                    .andExpect(status().isNoContent())
                    .andExpect(cookie().exists("REFRESH_TOKEN"))
                    .andExpect(cookie().maxAge("REFRESH_TOKEN", 0))
                    .andExpect(cookie().value("REFRESH_TOKEN", ""))
                    .andExpect(cookie().httpOnly("REFRESH_TOKEN", true))
                    .andReturn();

            // 브라우저는 이름과 경로가 모두 같아야 같은 쿠키로 보고 지운다
            assertThat(result.getResponse().getCookie("REFRESH_TOKEN").getPath())
                    .isEqualTo(loginCookie.getPath());
        }

        @Test
        @DisplayName("성공 - 로그인하지 않은 상태에서 호출해도 204이고 쿠키 삭제를 내려준다")
        void logout_anonymous_success() throws Exception {
            mockMvc.perform(post("/api/auth/logout")
                            .with(anonymous())
                            .with(csrf()))
                    .andExpect(status().isNoContent())
                    .andExpect(cookie().maxAge("REFRESH_TOKEN", 0));
        }
    }

    /**
     * 서명과 만료가 멀쩡한 토큰이라도 JwtRegistry에 없으면 거절되는지 본다.
     */
    @Nested
    @DisplayName("토큰 상태 관리 (JwtRegistry)")
    class TokenState {

        @Autowired
        private ScheduledAnnotationBeanPostProcessor scheduledProcessor;

        private MvcResult login(String username) throws Exception {
            return mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                            .param("username", username)
                            .param("password", "password1234")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andReturn();
        }

        private String accessTokenOf(MvcResult result) throws Exception {
            return JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.accessToken");
        }

        private Cookie refreshCookieOf(MvcResult result) {
            return result.getResponse().getCookie("REFRESH_TOKEN");
        }

        private int statusWithAccessToken(String accessToken) throws Exception {
            return mockMvc.perform(get("/api/users")
                            .with(anonymous())
                            .header("Authorization", "Bearer " + accessToken))
                    .andReturn().getResponse().getStatus();
        }

        private int statusOfRefresh(Cookie refreshCookie) throws Exception {
            return mockMvc.perform(post("/api/auth/refresh")
                            .with(anonymous())
                            .with(csrf())
                            .cookie(refreshCookie))
                    .andReturn().getResponse().getStatus();
        }

        private boolean onlineOf(String username) throws Exception {
            MvcResult result = mockMvc.perform(get("/api/users")).andExpect(status().isOk()).andReturn();
            java.util.List<Boolean> online = JsonPath.read(
                    result.getResponse().getContentAsString(StandardCharsets.UTF_8),
                    "$[?(@.username == '" + username + "')].online");
            return online.get(0);
        }

        @Test
        @DisplayName("필터 - 서명은 유효하지만 레지스트리에 없는(로그인으로 발급되지 않은) 액세스 토큰은 401")
        void filter_notRegisteredToken_fail() throws Exception {
            UUID kimId = createUser("kim");
            String notRegistered = jwtTokenProvider.generateAccessToken(new DiscodeitUserDetails(
                    new UserDto(kimId, "kim", "kim@test.com", null, false, Role.USER), "password1234"));

            assertThat(jwtTokenProvider.validate(notRegistered)).isTrue();
            assertThat(statusWithAccessToken(notRegistered)).isEqualTo(401);
        }

        @Test
        @DisplayName("동시 로그인 제한 - 같은 계정으로 다시 로그인하면 기존 토큰은 무효가 된다")
        void concurrentLogin_kicksOutOldLogin() throws Exception {
            createUser("kim");
            MvcResult first = login("kim");
            assertThat(statusWithAccessToken(accessTokenOf(first))).isEqualTo(200);

            MvcResult second = login("kim");

            assertThat(statusWithAccessToken(accessTokenOf(first))).isEqualTo(401);
            assertThat(statusOfRefresh(refreshCookieOf(first))).isEqualTo(401);
            assertThat(statusWithAccessToken(accessTokenOf(second))).isEqualTo(200);
        }

        @Test
        @DisplayName("권한 변경 - 권한이 바뀐 사용자는 강제 로그아웃된다 (기존 토큰 401)")
        void roleChange_forcesLogout() throws Exception {
            UUID kimId = createUser("kim");
            MvcResult kim = login("kim");
            assertThat(statusWithAccessToken(accessTokenOf(kim))).isEqualTo(200);

            mockMvc.perform(put("/api/auth/role")
                            .with(user("admin").roles("ADMIN"))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"userId": "%s", "newRole": "CHANNEL_MANAGER"}
                                    """.formatted(kimId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.role").value("CHANNEL_MANAGER"));

            assertThat(statusWithAccessToken(accessTokenOf(kim))).isEqualTo(401);
            assertThat(statusOfRefresh(refreshCookieOf(kim))).isEqualTo(401);

            // 다시 로그인하면 새 권한으로 정상 이용할 수 있다
            assertThat(statusWithAccessToken(accessTokenOf(login("kim")))).isEqualTo(200);
        }

        @Test
        @DisplayName("로그인 여부 - 로그인하면 online=true, 로그아웃하면 online=false")
        void online_followsLoginState() throws Exception {
            createUser("kim");
            createUser("lee");
            assertThat(onlineOf("kim")).isFalse();

            MvcResult kim = login("kim");
            assertThat(onlineOf("kim")).isTrue();
            assertThat(onlineOf("lee")).isFalse();

            mockMvc.perform(post("/api/auth/logout")
                            .with(anonymous())
                            .with(csrf())
                            .cookie(refreshCookieOf(kim)))
                    .andExpect(status().isNoContent());
            assertThat(onlineOf("kim")).isFalse();
        }

        @Test
        @DisplayName("로그아웃 - 액세스 토큰 없이 쿠키의 리프레시 토큰만으로 토큰이 무효화된다")
        void logout_invalidatesTokens() throws Exception {
            createUser("kim");
            MvcResult kim = login("kim");
            assertThat(statusWithAccessToken(accessTokenOf(kim))).isEqualTo(200);

            mockMvc.perform(post("/api/auth/logout")
                            .with(anonymous())
                            .with(csrf())
                            .cookie(refreshCookieOf(kim)))
                    .andExpect(status().isNoContent());

            assertThat(statusWithAccessToken(accessTokenOf(kim))).isEqualTo(401);
            assertThat(statusOfRefresh(refreshCookieOf(kim))).isEqualTo(401);
        }

        @Test
        @DisplayName("로그아웃 - 조작된 리프레시 토큰으로는 남을 로그아웃시킬 수 없다")
        void logout_forgedToken_doesNotInvalidate() throws Exception {
            createUser("kim");
            createUser("lee");
            MvcResult kim = login("kim");
            String[] kimRefresh = refreshCookieOf(kim).getValue().split("\\.");
            String[] leeRefresh = refreshCookieOf(login("lee")).getValue().split("\\.");

            // kim의 내용에 lee의 서명을 붙인 가짜 토큰
            mockMvc.perform(post("/api/auth/logout")
                            .with(anonymous())
                            .with(csrf())
                            .cookie(new Cookie("REFRESH_TOKEN", kimRefresh[0] + "." + kimRefresh[1] + "." + leeRefresh[2])))
                    .andExpect(status().isNoContent());

            assertThat(statusWithAccessToken(accessTokenOf(kim))).isEqualTo(200);
        }

        @Test
        @DisplayName("재발급 - 로테이션 후 헌 리프레시 토큰과 헌 액세스 토큰은 무효가 된다")
        void refresh_rotationInvalidatesOldTokens() throws Exception {
            createUser("kim");
            MvcResult kim = login("kim");

            MvcResult refreshed = mockMvc.perform(post("/api/auth/refresh")
                            .with(anonymous())
                            .with(csrf())
                            .cookie(refreshCookieOf(kim)))
                    .andExpect(status().isOk())
                    .andReturn();

            assertThat(statusOfRefresh(refreshCookieOf(kim))).isEqualTo(401);
            assertThat(statusWithAccessToken(accessTokenOf(kim))).isEqualTo(401);
            assertThat(statusWithAccessToken(accessTokenOf(refreshed))).isEqualTo(200);
            assertThat(statusOfRefresh(refreshCookieOf(refreshed))).isEqualTo(200);
        }

        @Test
        @DisplayName("재발급 - 서명은 유효하지만 레지스트리에 없는 리프레시 토큰은 401")
        void refresh_notRegisteredToken_fail() throws Exception {
            UUID kimId = createUser("kim");
            String notRegistered = jwtTokenProvider.generateRefreshToken(new DiscodeitUserDetails(
                    new UserDto(kimId, "kim", "kim@test.com", null, false, Role.USER), "password1234"));

            assertThat(jwtTokenProvider.validateRefreshToken(notRegistered)).isTrue();
            assertThat(statusOfRefresh(new Cookie("REFRESH_TOKEN", notRegistered))).isEqualTo(401);
        }

        @Test
        @DisplayName("스케줄링 - 만료 토큰 정리 작업이 5분 간격으로 등록되어 있다")
        void scheduling_clearExpiredIsRegistered() {
            assertThat(scheduledProcessor.getScheduledTasks())
                    .anySatisfy(task -> {
                        assertThat(task.getTask().toString()).contains("clearExpiredJwtInformation");
                        assertThat(task.getTask()).isInstanceOf(FixedDelayTask.class);
                        assertThat(((FixedDelayTask) task.getTask()).getIntervalDuration())
                                .isEqualTo(java.time.Duration.ofMinutes(5));
                    });
        }
    }
}
