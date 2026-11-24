package com.sprint.mission.discodeit.config;

import com.sprint.mission.discodeit.security.SpaCsrfTokenRequestHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf
                //기본값 HttpSessionCsrfTokenRepository -> 쿠키(XSRF-TOKEN)에 저장
                //프론트 JS가 쿠키를 읽어야 하므로 HttpOnly = false
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        //기본값 XorCsrfTokenRequestAttributeHandler -> SPA용 핸들러
                        .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler())
                );
        return http.build();
    }
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
