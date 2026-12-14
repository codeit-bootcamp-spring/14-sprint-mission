package com.sprint.mission.discodeit.config;

import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;

/**
 * 요청 스레드의 MDC(requestId 등)와 SecurityContext를
 * 비동기 스레드로 복사해 주는 데코레이터
 */
public class ContextCopyingTaskDecorator implements TaskDecorator {

    @Override
    public Runnable decorate(Runnable runnable) {
        // --여기는 "요청 스레드"에서 실행됨: 현재 값을 캡쳐--
        Map<String, String> mdcContext = MDC.getCopyOfContextMap();
        SecurityContext securityContext = SecurityContextHolder.getContext();

        return () -> {
            // 여기부터는 "비동기 스레드"에서 실행됨
            try {
                if (mdcContext != null) {
                    MDC.setContextMap(mdcContext);
                }
                SecurityContext copied = SecurityContextHolder.createEmptyContext();
                copied.setAuthentication(securityContext.getAuthentication());
                SecurityContextHolder.setContext(copied);

                runnable.run();
            } finally {
                // 스레드 풀의 스레드는 재사용되므로 반드시 정리
                MDC.clear();
                SecurityContextHolder.clearContext();
            }
        };
    }
}
