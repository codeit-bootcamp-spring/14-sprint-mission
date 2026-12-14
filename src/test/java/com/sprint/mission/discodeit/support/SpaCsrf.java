package com.sprint.mission.discodeit.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import jakarta.servlet.http.Cookie;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * 실제 프론트엔드(SPA)와 같은 방식으로 CSRF 토큰을 붙입니다.
 * 1) GET /api/auth/csrf-token 으로 XSRF-TOKEN 쿠키 발급
 * 2) 요청에 쿠키 + X-XSRF-TOKEN 헤더로 같은 값을 담아 전송
 */
public final class SpaCsrf {

  private SpaCsrf() {
  }

  public static RequestPostProcessor spaCsrf(MockMvc mockMvc) throws Exception {
    Cookie token = mockMvc.perform(get("/api/auth/csrf-token"))
        .andReturn().getResponse().getCookie("XSRF-TOKEN");
    return request -> {
      List<Cookie> cookies = new ArrayList<>();
      if (request.getCookies() != null) {
        cookies.addAll(Arrays.asList(request.getCookies()));
      }
      cookies.add(token);
      request.setCookies(cookies.toArray(Cookie[]::new));
      request.addHeader("X-XSRF-TOKEN", token.getValue());
      return request;
    };
  }
}
