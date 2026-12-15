package com.sprint.mission.discodeit.common.config;

import com.sprint.mission.discodeit.notification.domain.NotificationRecipientPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NotificationConfig {

  @Bean
  public NotificationRecipientPolicy notificationRecipientPolicy() {
    return new NotificationRecipientPolicy();
  }
}
