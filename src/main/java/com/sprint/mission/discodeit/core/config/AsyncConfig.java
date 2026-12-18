package com.sprint.mission.discodeit.core.config;

import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;
import java.util.Objects;


@EnableAsync
@Configuration
public class AsyncConfig {

    @Bean
    public TaskExecutor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(10);
        executor.setTaskDecorator(runnable -> {
            SecurityContext callerSecurityContext = SecurityContextHolder.getContext();
            Map<String, String> callerMdcContext = MDC.getCopyOfContextMap();

            return () ->{
                try {
                    SecurityContextHolder.setContext(callerSecurityContext);
                    if (Objects.nonNull(callerMdcContext)) {
                        MDC.setContextMap(callerMdcContext);
                    }

                    runnable.run();
                } finally {
                    SecurityContextHolder.clearContext();
                    MDC.clear();
                }


            };
        });
        executor.initialize();
        return executor;
    }
}
