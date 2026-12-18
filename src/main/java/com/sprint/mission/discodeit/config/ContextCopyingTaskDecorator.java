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
        //여기는 "요청 스레드"에서 실행됨 → 값 복사
        Map<String, String> mdc = MDC.getCopyOfContextMap();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        //이 람다는 "비동기 스레드"에서 실행됨 → 복사한 값 심기
        return () -> {
            try {
                if (mdc != null) {
                    MDC.setContextMap(mdc);
                }
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(authentication);
                SecurityContextHolder.setContext(context);

                runnable.run();
            } finally {
                //스레드 풀은 스레드를 재사용하니까 꼭 비워야 함
                MDC.clear();
                SecurityContextHolder.clearContext();
            }
        };
    }
}