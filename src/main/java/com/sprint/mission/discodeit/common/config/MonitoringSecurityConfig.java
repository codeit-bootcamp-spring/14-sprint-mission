package com.sprint.mission.discodeit.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class MonitoringSecurityConfig {

  @Bean
  @Order(1)
  public SecurityFilterChain monitoringFilterChain(
      HttpSecurity http,
      @Value("${discodeit.monitoring.username}") String username,
      @Value("${discodeit.monitoring.password}") String password
  ) throws Exception {
    PasswordEncoder encoder = new BCryptPasswordEncoder();

    UserDetails prometheus = User.withUsername(username)
        .password(encoder.encode(password))
        .roles("MONITORING")
        .build();

    InMemoryUserDetailsManager users =
        new InMemoryUserDetailsManager(prometheus);

    DaoAuthenticationProvider provider =
        new DaoAuthenticationProvider(users);

    provider.setPasswordEncoder(encoder);

    http
        .securityMatcher("/actuator/prometheus")
        .authenticationManager(new ProviderManager(provider))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(HttpMethod.GET,
                "/actuator/prometheus")
            .hasRole("MONITORING")
            .anyRequest().denyAll())
        .httpBasic(Customizer.withDefaults())
        .sessionManagement(session ->
            session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    return http.build();
  }
}
