package com.sprint.mission.discodeit.common.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "discodeit.async")
public record AsyncProperties(
    int corePoolSize,
    int maxPoolSize,
    int queueCapacity,
    Duration awaitTermination
) {

}
