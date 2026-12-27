package com.sprint.mission.discodeit.config;

import java.util.Map;
import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

public class ContextCopyingTaskDecorator implements TaskDecorator {

    @Override
    public Runnable decorate(Runnable runnable) {
        // 요청 스레드에서 실행: 값 복사
        Map<String, String> mdc = MDC.getCopyOfContextMap();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        return () -> {
            // 실행될 스레드의 원래 상태 기억 (CallerRunsPolicy면 요청 스레드일 수 있음)
            Map<String, String> previousMdc = MDC.getCopyOfContextMap();
            SecurityContext previousContext = SecurityContextHolder.getContext();
            try {
                if (mdc != null) {
                    MDC.setContextMap(mdc);
                }
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(authentication);
                SecurityContextHolder.setContext(context);

                runnable.run();
            } finally {
                // 원래 상태로 복구
                if (previousMdc != null) {
                    MDC.setContextMap(previousMdc);
                } else {
                    MDC.clear();
                }
                SecurityContextHolder.setContext(previousContext);
            }
        };
    }
}