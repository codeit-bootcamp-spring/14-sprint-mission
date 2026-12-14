package com.sprint.mission.discodeit.support;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.entity.Role;
import com.sprint.mission.discodeit.security.DiscodeitUserDetails;
import java.util.UUID;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * 기존 API 통합 테스트용: 로그인한 사용자 + CSRF 토큰이 기본으로 붙는 MockMvc 를 만듭니다.
 */
public final class TestAuth {

  private TestAuth() {
  }

  /** 모든 요청에 SPA 방식 CSRF 토큰이 자동으로 붙는 MockMvc */
  public static MockMvc mockMvcWithCsrf(WebApplicationContext context) throws Exception {
    MockMvc base = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    return MockMvcBuilders.webAppContextSetup(context)
        .apply(springSecurity())
        .defaultRequest(get("/").with(SpaCsrf.spaCsrf(base)))
        .build();
  }

  /** 이후 요청(및 서비스 직접 호출)을 해당 사용자로 인증된 상태로 만듭니다. */
  public static void loginAs(UserDto user) {
    DiscodeitUserDetails principal = new DiscodeitUserDetails(user, "");
    TestSecurityContextHolder.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
        principal, null, principal.getAuthorities()));
  }

  /** ADMIN(권한 계층상 모든 권한 포함)으로 로그인 */
  public static void loginAsAdmin() {
    loginAs(new UserDto(UUID.randomUUID(), "test-admin", "test-admin@example.com", null, true,
        Role.ADMIN));
  }

  /** 특정 id 를 가진 사용자로 로그인 (본인 확인 테스트용) */
  public static void loginAsUserId(UUID userId) {
    loginAs(new UserDto(userId, "test-user", "test-user@example.com", null, true, Role.USER));
  }

  public static void logout() {
    TestSecurityContextHolder.clearContext();
  }
}
