package com.sprint.mission.discodeit.global.config;

import java.util.Map;
import org.slf4j.MDC;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.task.TaskDecorator;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

@Configuration
@EnableAsync
@EnableRetry
public class AsyncConfig {

  @Bean
  public TaskDecorator taskDecorator() {
    return task -> {
      Map<String, String> requestMdc = MDC.getCopyOfContextMap();
      Authentication authentication =
          SecurityContextHolder.getContext().getAuthentication();

      return () -> {
        Map<String, String> previousMdc = MDC.getCopyOfContextMap();
        SecurityContext previousContext = SecurityContextHolder.getContext();

        try {
          if (requestMdc == null) MDC.clear();
          else MDC.setContextMap(requestMdc);

          SecurityContext context = SecurityContextHolder.createEmptyContext();
          context.setAuthentication(authentication);
          SecurityContextHolder.setContext(context);

          task.run();
        } finally {
          if (previousMdc == null) MDC.clear();
          else MDC.setContextMap(previousMdc);

          SecurityContextHolder.setContext(previousContext);
        }
      };
    };
  }

  @Bean
  public ThreadPoolTaskExecutor taskExecutor(TaskDecorator taskDecorator) {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setCorePoolSize(4);
    executor.setMaxPoolSize(8);
    executor.setQueueCapacity(100);
    executor.setTaskDecorator(taskDecorator);
    return executor;
  }
}
