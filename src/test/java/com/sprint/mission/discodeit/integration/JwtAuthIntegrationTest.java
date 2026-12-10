package com.sprint.mission.discodeit.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.RoleUpdateRequest;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.entity.Role;
import com.sprint.mission.discodeit.security.jwt.JwtTokenProvider;
import com.sprint.mission.discodeit.service.UserService;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * 실제 필터 체인을 거쳐 JWT 로그인 ~ 재발급 ~ 로그아웃 흐름을 검증합니다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class JwtAuthIntegrationTest {

  private static final String PASSWORD = "Password1!";

  @Autowired
  private MockMvc mockMvc;
  @Autowired
  private ObjectMapper objectMapper;
  @Autowired
  private UserService userService;

  @Value("${discodeit.admin.username}")
  private String adminUsername;
  @Value("${discodeit.admin.password}")
  private String adminPassword;

  private record Tokens(String accessToken, String refreshToken, MvcResult result) {

  }

  private UserDto createUser(String username) {
    return userService.create(
        new UserCreateRequest(username, username + "@example.com", PASSWORD), Optional.empty());
  }

  private Tokens login(String username, String password) throws Exception {
    MvcResult result = mockMvc.perform(post("/api/auth/login")
            .with(csrf())
            .contentType(MediaType.APPLICATION_FORM_URLENCODED_VALUE)
            .formFields(MultiValueMap.fromMultiValue(Map.of(
                "username", List.of(username),
                "password", List.of(password)
            ))))
        .andExpect(status().isOk())
        .andReturn();
    JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
    Cookie refreshCookie = result.getResponse()
        .getCookie(JwtTokenProvider.REFRESH_TOKEN_COOKIE_NAME);
    assertThat(refreshCookie).isNotNull();
    return new Tokens(body.get("accessToken").asString(), refreshCookie.getValue(), result);
  }

  private Tokens refresh(String refreshToken) throws Exception {
    MvcResult result = mockMvc.perform(post("/api/auth/refresh")
            .with(csrf())
            .cookie(new Cookie(JwtTokenProvider.REFRESH_TOKEN_COOKIE_NAME, refreshToken)))
        .andExpect(status().isOk())
        .andReturn();
    JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
    String newRefresh = result.getResponse()
        .getCookie(JwtTokenProvider.REFRESH_TOKEN_COOKIE_NAME).getValue();
    return new Tokens(body.get("accessToken").asString(), newRefresh, result);
  }

  private String bearer(String accessToken) {
    return "Bearer " + accessToken;
  }

  @Test
  @DisplayName("로그인 성공 시 엑세스 토큰은 Body, 리프레시 토큰은 HttpOnly 쿠키로 발급되고 세션은 만들지 않는다")
  void login_IssuesTokens_WithoutSession() throws Exception {
    createUser("jwtlogin");

    Tokens tokens = login("jwtlogin", PASSWORD);

    assertThat(tokens.accessToken()).isNotBlank();
    assertThat(tokens.result().getResponse()
        .getCookie(JwtTokenProvider.REFRESH_TOKEN_COOKIE_NAME).isHttpOnly()).isTrue();
    assertThat(tokens.result().getRequest().getSession(false)).isNull();
  }

  @Test
  @DisplayName("Bearer 토큰이 있으면 인증되고, 없거나 잘못되면 401")
  void bearerToken_Authenticates() throws Exception {
    createUser("jwtbearer");
    Tokens tokens = login("jwtbearer", PASSWORD);

    mockMvc.perform(get("/api/users")
            .header(HttpHeaders.AUTHORIZATION, bearer(tokens.accessToken())))
        .andExpect(status().isOk());

    mockMvc.perform(get("/api/users"))
        .andExpect(status().isUnauthorized());

    mockMvc.perform(get("/api/users")
            .header(HttpHeaders.AUTHORIZATION, bearer("invalid.token.value")))
        .andExpect(status().isUnauthorized());

    // 리프레시 토큰은 엑세스 토큰으로 쓸 수 없음
    mockMvc.perform(get("/api/users")
            .header(HttpHeaders.AUTHORIZATION, bearer(tokens.refreshToken())))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("리프레시 토큰으로 재발급하면 토큰이 교체(Rotation)되어 이전 토큰은 쓸 수 없다")
  void refresh_RotatesTokens() throws Exception {
    createUser("jwtrefresh");
    Tokens first = login("jwtrefresh", PASSWORD);

    Tokens second = refresh(first.refreshToken());
    assertThat(second.accessToken()).isNotEqualTo(first.accessToken());
    assertThat(second.refreshToken()).isNotEqualTo(first.refreshToken());

    // 새 엑세스 토큰은 사용 가능
    mockMvc.perform(get("/api/users")
            .header(HttpHeaders.AUTHORIZATION, bearer(second.accessToken())))
        .andExpect(status().isOk());

    // 이전 엑세스 토큰, 이전 리프레시 토큰은 무효
    mockMvc.perform(get("/api/users")
            .header(HttpHeaders.AUTHORIZATION, bearer(first.accessToken())))
        .andExpect(status().isUnauthorized());
    mockMvc.perform(post("/api/auth/refresh")
            .with(csrf())
            .cookie(new Cookie(JwtTokenProvider.REFRESH_TOKEN_COOKIE_NAME, first.refreshToken())))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
  }

  @Test
  @DisplayName("리프레시 토큰 쿠키 없이 재발급하면 401")
  void refresh_WithoutCookie() throws Exception {
    mockMvc.perform(post("/api/auth/refresh").with(csrf()))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("같은 계정으로 다시 로그인하면 이전 로그인의 토큰은 무효화된다")
  void concurrentLogin_InvalidatesPrevious() throws Exception {
    createUser("jwtconcurrent");
    Tokens first = login("jwtconcurrent", PASSWORD);
    Tokens second = login("jwtconcurrent", PASSWORD);

    mockMvc.perform(get("/api/users")
            .header(HttpHeaders.AUTHORIZATION, bearer(first.accessToken())))
        .andExpect(status().isUnauthorized());
    mockMvc.perform(get("/api/users")
            .header(HttpHeaders.AUTHORIZATION, bearer(second.accessToken())))
        .andExpect(status().isOk());
  }

  @Test
  @DisplayName("로그아웃하면 리프레시 토큰 쿠키가 삭제되고 토큰이 무효화된다")
  void logout_InvalidatesTokens() throws Exception {
    createUser("jwtlogout");
    Tokens tokens = login("jwtlogout", PASSWORD);

    mockMvc.perform(post("/api/auth/logout")
            .with(csrf())
            .cookie(new Cookie(JwtTokenProvider.REFRESH_TOKEN_COOKIE_NAME, tokens.refreshToken())))
        .andExpect(status().isNoContent())
        .andExpect(cookie().maxAge(JwtTokenProvider.REFRESH_TOKEN_COOKIE_NAME, 0));

    mockMvc.perform(get("/api/users")
            .header(HttpHeaders.AUTHORIZATION, bearer(tokens.accessToken())))
        .andExpect(status().isUnauthorized());
    mockMvc.perform(post("/api/auth/refresh")
            .with(csrf())
            .cookie(new Cookie(JwtTokenProvider.REFRESH_TOKEN_COOKIE_NAME, tokens.refreshToken())))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("로그인 여부(online)는 JwtRegistry 기준으로 판단한다")
  void online_ReflectsRegistry() throws Exception {
    createUser("jwtonline");
    Tokens tokens = login("jwtonline", PASSWORD);

    mockMvc.perform(get("/api/users")
            .header(HttpHeaders.AUTHORIZATION, bearer(tokens.accessToken())))
        .andExpect(jsonPath("$[?(@.username == 'jwtonline')].online", hasItem(true)));

    mockMvc.perform(post("/api/auth/logout")
            .with(csrf())
            .cookie(new Cookie(JwtTokenProvider.REFRESH_TOKEN_COOKIE_NAME, tokens.refreshToken())))
        .andExpect(status().isNoContent());

    Tokens other = login(createUser("jwtviewer").username(), PASSWORD);
    mockMvc.perform(get("/api/users")
            .header(HttpHeaders.AUTHORIZATION, bearer(other.accessToken())))
        .andExpect(jsonPath("$[?(@.username == 'jwtonline')].online", hasItem(false)));
  }

  @Test
  @DisplayName("권한이 변경된 사용자는 강제 로그아웃된다")
  void roleChange_ForcesLogout() throws Exception {
    UserDto target = createUser("jwtrole");
    Tokens targetTokens = login("jwtrole", PASSWORD);
    Tokens adminTokens = login(adminUsername, adminPassword);

    mockMvc.perform(put("/api/auth/role")
            .with(csrf())
            .header(HttpHeaders.AUTHORIZATION, bearer(adminTokens.accessToken()))
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(
                new RoleUpdateRequest(target.id(), Role.CHANNEL_MANAGER))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.role").value("CHANNEL_MANAGER"));

    mockMvc.perform(get("/api/users")
            .header(HttpHeaders.AUTHORIZATION, bearer(targetTokens.accessToken())))
        .andExpect(status().isUnauthorized());
    mockMvc.perform(post("/api/auth/refresh")
            .with(csrf())
            .cookie(new Cookie(JwtTokenProvider.REFRESH_TOKEN_COOKIE_NAME,
                targetTokens.refreshToken())))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("Me API 는 삭제되었다")
  void meApi_Removed() throws Exception {
    createUser("jwtme");
    Tokens tokens = login("jwtme", PASSWORD);

    mockMvc.perform(get("/api/auth/me")
            .header(HttpHeaders.AUTHORIZATION, bearer(tokens.accessToken())))
        .andExpect(result -> assertThat(result.getResponse().getStatus()).isNotEqualTo(200));
  }
}
