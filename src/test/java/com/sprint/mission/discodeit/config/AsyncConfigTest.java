package com.sprint.mission.discodeit.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

class AsyncConfigTest {

    private ThreadPoolTaskExecutor executor;

    @BeforeEach
    void setUp() {
        executor = (ThreadPoolTaskExecutor) new AsyncConfig().taskExecutor();
        executor.afterPropertiesSet();
    }

    @AfterEach
    void tearDown() {
        executor.shutdown();
        MDC.clear();
        SecurityContextHolder.clearContext();
    }

    private void loginAs(String username) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new TestingAuthenticationToken(username, "password"));
        SecurityContextHolder.setContext(context);
    }

    private String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? null : authentication.getName();
    }

    @Test
    @DisplayName("TaskDecorator - 요청 스레드의 MDC Request ID와 인증 정보가 비동기 스레드에서도 유지된다")
    void decorator_copiesContext() throws Exception {
        MDC.put("requestId", "req-1234");
        loginAs("kim");

        Future<String[]> result = executor.submit(() -> new String[] {
            Thread.currentThread().getName(), MDC.get("requestId"), currentUsername()});

        String[] seen = result.get();
        assertThat(seen[0]).startsWith("async-").isNotEqualTo(Thread.currentThread().getName());
        assertThat(seen[1]).isEqualTo("req-1234");
        assertThat(seen[2]).isEqualTo("kim");
    }

    @Test
    @DisplayName("TaskDecorator - 작업이 끝나면 비동기 스레드에 남긴 정보를 치워서, 다음 작업에 섞이지 않는다")
    void decorator_clearsAfterRun() throws Exception {
        MDC.put("requestId", "req-1234");
        loginAs("kim");
        // 스레드 풀의 모든 스레드에 한 번씩 kim의 정보를 실어 보낸다
        for (int i = 0; i < 20; i++) {
            executor.submit(() -> MDC.get("requestId")).get();
        }

        // 요청이 끝난 상황: 요청 스레드의 정보를 지운다
        MDC.clear();
        SecurityContextHolder.clearContext();

        // 같은 스레드들이 다시 쓰여도 이전 요청의 정보가 남아 있지 않다
        for (int i = 0; i < 20; i++) {
            String[] seen = executor.submit(() -> new String[] {MDC.get("requestId"), currentUsername()}).get();
            assertThat(seen[0]).isNull();
            assertThat(seen[1]).isNull();
        }
    }
}
