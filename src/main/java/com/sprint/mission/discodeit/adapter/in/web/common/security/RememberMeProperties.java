package com.sprint.mission.discodeit.adapter.in.web.common.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "auth.remember-me")
public record RememberMeProperties(@NotBlank String key,
                                   @NotNull Integer tokenValiditySeconds) {
}
