package com.sprint.mission.discodeit.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static com.sprint.mission.discodeit.support.SpaCsrf.spaCsrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserRoleUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.Role;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.security.UserSessionManager;
import com.sprint.mission.discodeit.service.UserService;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Spring Security 미션 요구사항 검증용 통합 테스트
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthApiIntegrationTest {

  private static final String PASSWORD = "Password1!";

  @Autowired
  private MockMvc mockMvc;
  @Autowired
  private ObjectMapper objectMapper;
  @Autowired
  private UserService userService;
  @Autowired
  private UserRepository userRepository;
  @Autowired
  private ChannelRepository channelRepository;
  @Autowired
  private MessageRepository messageRepository;
  @Autowired
  private UserSessionManager userSessionManager;

  private UserDto createUser(String username) {
    return userService.create(
        new UserCreateRequest(username, username + "@example.com", PASSWORD), Optional.empty());
  }

  private void changeRole(UserDto user, Role role) {
    User entity = userRepository.findById(user.id()).orElseThrow();
    entity.updateRole(role);
    userRepository.saveAndFlush(entity);
  }

  private MvcResult login(String username, boolean rememberMe) throws Exception {
    return mockMvc.perform(post("/api/auth/login")
            .param("username", username)
            .param("password", PASSWORD)
            .param("remember-me", String.valueOf(rememberMe))
            .with(spaCsrf(mockMvc)))
        .andExpect(status().isOk())
        .andReturn();
  }

  private MockHttpSession loginSession(String username) throws Exception {
    return (MockHttpSession) login(username, false).getRequest().getSession(false);
  }

  @Test
  @DisplayName("CSRF 토큰 발급 - 203 응답과 XSRF-TOKEN 쿠키")
  void csrfToken() throws Exception {
    mockMvc.perform(get("/api/auth/csrf-token"))
        .andExpect(status().isNonAuthoritativeInformation())
        .andExpect(cookie().exists("XSRF-TOKEN"))
        .andExpect(cookie().httpOnly("XSRF-TOKEN", false));
  }

  @Test
  @DisplayName("CSRF 토큰 없이 POST 하면 403")
  void postWithoutCsrf_Forbidden() throws Exception {
    mockMvc.perform(post("/api/auth/login")
            .param("username", "nobody")
            .param("password", PASSWORD))
        .andExpect(status().isForbidden());
  }

  @Test
  @DisplayName("SPA 방식 - 쿠키의 토큰을 X-XSRF-TOKEN 헤더로 보내면 통과")
  void csrfHeaderFromCookie() throws Exception {
    createUser("spauser");
    Cookie xsrf = mockMvc.perform(get("/api/auth/csrf-token"))
        .andReturn().getResponse().getCookie("XSRF-TOKEN");

    mockMvc.perform(post("/api/auth/login")
            .cookie(xsrf)
            .header("X-XSRF-TOKEN", xsrf.getValue())
            .param("username", "spauser")
            .param("password", PASSWORD))
        .andExpect(status().isOk());
  }

  @Test
  @DisplayName("회원가입 - 인증 없이 가능, 비밀번호는 BCrypt 해시, 기본 권한 USER")
  void signUp() throws Exception {
    UserCreateRequest request = new UserCreateRequest("newbie", "newbie@example.com", PASSWORD);
    MockMultipartFile part = new MockMultipartFile("userCreateRequest", "",
        MediaType.APPLICATION_JSON_VALUE, objectMapper.writeValueAsBytes(request));

    mockMvc.perform(multipart("/api/users").file(part).with(spaCsrf(mockMvc)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.role", is("USER")));

    User saved = userRepository.findByUsername("newbie").orElseThrow();
    assertThat(saved.getPassword()).isNotEqualTo(PASSWORD).startsWith("$2a$");
  }

  @Test
  @DisplayName("로그인 성공 - 200 UserDto (online=true)")
  void login_Success() throws Exception {
    createUser("loginuser");

    mockMvc.perform(post("/api/auth/login")
            .param("username", "loginuser")
            .param("password", PASSWORD)
            .with(spaCsrf(mockMvc)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.username", is("loginuser")))
        .andExpect(jsonPath("$.online", is(true)))
        .andExpect(jsonPath("$.role", is("USER")));
  }

  @Test
  @DisplayName("로그인 실패 - 401 ErrorResponse")
  void login_Failure() throws Exception {
    createUser("wrongpw");

    mockMvc.perform(post("/api/auth/login")
            .param("username", "wrongpw")
            .param("password", "Wrong1234!")
            .with(spaCsrf(mockMvc)))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code", is("INVALID_USER_CREDENTIALS")))
        .andExpect(jsonPath("$.status", is(401)));
  }

  @Test
  @DisplayName("/api/auth/me - 로그인 전 401, 로그인 후 200")
  void me() throws Exception {
    createUser("meuser");
    mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());

    MockHttpSession session = loginSession("meuser");
    mockMvc.perform(get("/api/auth/me").session(session))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.username", is("meuser")));
  }

  @Test
  @DisplayName("로그아웃 - 204, 이후 세션으로 접근하면 401")
  void logout() throws Exception {
    createUser("logoutuser");
    MockHttpSession session = loginSession("logoutuser");

    mockMvc.perform(post("/api/auth/logout").session(session).with(spaCsrf(mockMvc)))
        .andExpect(status().isNoContent());
    mockMvc.perform(get("/api/auth/me").session(session))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("권한 수정 - USER 는 403, ADMIN 은 200 + 대상자 세션 만료")
  void updateRole() throws Exception {
    UserDto target = createUser("target");
    UserDto admin = createUser("boss");
    changeRole(admin, Role.ADMIN);
    MockHttpSession targetSession = loginSession("target");
    MockHttpSession adminSession = loginSession("boss");
    String body = objectMapper.writeValueAsString(
        new UserRoleUpdateRequest(target.id(), Role.CHANNEL_MANAGER));

    mockMvc.perform(put("/api/auth/role").session(targetSession).with(spaCsrf(mockMvc))
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isForbidden());

    mockMvc.perform(put("/api/auth/role").session(adminSession).with(spaCsrf(mockMvc))
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.role", is("CHANNEL_MANAGER")));

    // 세션 만료는 커밋 이후(AFTER_COMMIT)에 일어나므로, 커밋 전에는 아직 살아 있다
    mockMvc.perform(get("/api/auth/me").session(targetSession))
        .andExpect(status().isOk());

    // 테스트 트랜잭션을 실제로 커밋해서 AFTER_COMMIT 리스너를 실행시킨다
    TestTransaction.flagForCommit();
    TestTransaction.end();
    try {
      // 권한이 바뀐 사용자의 기존 세션은 무효화된다
      mockMvc.perform(get("/api/auth/me").session(targetSession))
          .andExpect(status().isUnauthorized());
    } finally {
      // 커밋된 데이터는 롤백되지 않으므로 직접 정리
      userRepository.deleteAllById(List.of(target.id(), admin.id()));
    }
  }

  @Test
  @DisplayName("권한 수정 - 롤백되면 대상자 세션은 유지된다")
  void updateRole_rollback_keepsSession() throws Exception {
    UserDto target = createUser("target2");
    UserDto admin = createUser("boss2");
    changeRole(admin, Role.ADMIN);
    MockHttpSession targetSession = loginSession("target2");
    MockHttpSession adminSession = loginSession("boss2");
    String body = objectMapper.writeValueAsString(
        new UserRoleUpdateRequest(target.id(), Role.CHANNEL_MANAGER));

    mockMvc.perform(put("/api/auth/role").session(adminSession).with(spaCsrf(mockMvc))
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isOk());

    // 트랜잭션 롤백 -> AFTER_COMMIT 리스너가 실행되지 않음
    TestTransaction.flagForRollback();
    TestTransaction.end();

    assertThat(userSessionManager.isOnline(target.id())).isTrue();
  }

  @Test
  @DisplayName("퍼블릭 채널 생성 - USER 403, CHANNEL_MANAGER/ADMIN(계층) 201")
  void publicChannelPermission() throws Exception {
    createUser("plain");
    UserDto manager = createUser("manager");
    changeRole(manager, Role.CHANNEL_MANAGER);
    UserDto admin = createUser("admin2");
    changeRole(admin, Role.ADMIN);
    String body = objectMapper.writeValueAsString(new PublicChannelCreateRequest("공지", "설명"));

    mockMvc.perform(post("/api/channels/public").session(loginSession("plain")).with(spaCsrf(mockMvc))
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isForbidden());
    mockMvc.perform(post("/api/channels/public").session(loginSession("manager")).with(spaCsrf(mockMvc))
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isCreated());
    mockMvc.perform(post("/api/channels/public").session(loginSession("admin2")).with(spaCsrf(mockMvc))
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isCreated());
  }

  @Test
  @DisplayName("동시 로그인 제한 - 다시 로그인하면 이전 세션은 401")
  void concurrentSession() throws Exception {
    createUser("dupuser");
    MockHttpSession first = loginSession("dupuser");
    MockHttpSession second = loginSession("dupuser");

    mockMvc.perform(get("/api/auth/me").session(first)).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/api/auth/me").session(second)).andExpect(status().isOk());
  }

  @Test
  @DisplayName("RememberMe - 세션 없이 remember-me 쿠키만으로 인증 유지")
  void rememberMe() throws Exception {
    createUser("keepme");
    Cookie rememberMe = login("keepme", true).getResponse().getCookie("remember-me");
    assertThat(rememberMe).isNotNull();

    mockMvc.perform(get("/api/auth/me").cookie(rememberMe))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.username", is("keepme")));
  }

  @Test
  @DisplayName("사용자 수정/삭제 - 본인이 아니면 403")
  void userOwnership() throws Exception {
    UserDto owner = createUser("owner");
    createUser("stranger");

    mockMvc.perform(delete("/api/users/{userId}", owner.id())
            .session(loginSession("stranger")).with(spaCsrf(mockMvc)))
        .andExpect(status().isForbidden());
    mockMvc.perform(delete("/api/users/{userId}", owner.id())
            .session(loginSession("owner")).with(spaCsrf(mockMvc)))
        .andExpect(status().isNoContent());
  }

  @Test
  @DisplayName("메시지 수정 - 작성자가 아니면 403")
  void messageOwnership() throws Exception {
    UserDto author = createUser("author");
    createUser("other");
    Channel channel = channelRepository.save(new Channel(ChannelType.PUBLIC, "general", null));
    Message message = messageRepository.save(new Message("hello", channel,
        userRepository.findById(author.id()).orElseThrow(), List.of()));
    String body = objectMapper.writeValueAsString(new MessageUpdateRequest("edited"));

    mockMvc.perform(patch("/api/messages/{messageId}", message.getId())
            .session(loginSession("other")).with(spaCsrf(mockMvc))
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isForbidden());
    mockMvc.perform(patch("/api/messages/{messageId}", message.getId())
            .session(loginSession("author")).with(spaCsrf(mockMvc))
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", is("edited")));
  }

  @Test
  @DisplayName("어드민 계정은 애플리케이션 시작 시 초기화된다")
  void adminInitialized() {
    assertThat(userRepository.existsByRole(Role.ADMIN)).isTrue();
  }
}
