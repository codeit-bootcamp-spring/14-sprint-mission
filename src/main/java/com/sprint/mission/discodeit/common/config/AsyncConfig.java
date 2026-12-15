package com.sprint.mission.discodeit.common.config;

import com.sprint.mission.discodeit.common.async.ContextTaskDecorator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableAsync
@EnableConfigurationProperties(AsyncProperties.class)
public class AsyncConfig {

  @Bean
  public ThreadPoolTaskExecutor eventTaskExecutor(AsyncProperties asyncProperties) {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

//  m3pro 5 P core 6 E Core 총 11코어
    int processors = Runtime.getRuntime().availableProcessors();

    executor.setCorePoolSize(asyncProperties.corePoolSize());
//    executor.setCorePoolSize(processors);
    executor.setMaxPoolSize(asyncProperties.maxPoolSize());
//    executor.setMaxPoolSize(processors * 2);
    executor.setQueueCapacity(asyncProperties.queueCapacity());
    executor.setThreadNamePrefix("event-");
    executor.setTaskDecorator(new ContextTaskDecorator());

    executor.setWaitForTasksToCompleteOnShutdown(true);
    executor.setAwaitTerminationSeconds(
        Math.toIntExact(asyncProperties.awaitTermination().toSeconds()));

    return executor;
  }
}
