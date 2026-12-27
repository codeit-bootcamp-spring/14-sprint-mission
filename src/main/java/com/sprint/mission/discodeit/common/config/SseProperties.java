package com.sprint.mission.discodeit.common.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "discodeit.sse")
public record SseProperties(
    Duration timeout,
    Duration pingInterval,
    Duration messageRetention,
    int maxMessageCount
) {

}
