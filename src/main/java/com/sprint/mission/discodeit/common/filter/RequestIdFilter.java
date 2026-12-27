package com.sprint.mission.discodeit.common.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

  public static final String REQUEST_ID = "requestId";

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {

    long startedAt = System.nanoTime();
    String requestId = UUID.randomUUID().toString();
    MDC.put(REQUEST_ID, requestId);

    try {
      response.setHeader("X-Request-ID", requestId);
      filterChain.doFilter(request, response);
    } finally {
      long duration = (System.nanoTime() - startedAt) / 1_000_000;
      log.info("요청 종료 소요 시간 = {}ms", duration);
      MDC.remove(REQUEST_ID);
    }
  }
}
