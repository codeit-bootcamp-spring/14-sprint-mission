package com.sprint.mission.discodeit.config;

import com.sprint.mission.discodeit.security.CustomAccessDeniedHandler;
import com.sprint.mission.discodeit.security.LoginFailureHandler;
import com.sprint.mission.discodeit.security.LoginSuccessHandler;
import com.sprint.mission.discodeit.security.SpaCsrfTokenRequestHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.expression.method.DefaultMethodSecurityExpressionHandler;
import org.springframework.security.access.expression.method.MethodSecurityExpressionHandler;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity // @PreAuthorize 사용 가능
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, LoginSuccessHandler loginSuccessHandler,
                                           LoginFailureHandler loginFailureHandler, CustomAccessDeniedHandler accessDeniedHandler,
                                           SessionRegistry sessionRegistry, UserDetailsService userDetailsService,
                                           @Value ("${discodeit.security.remember-me.key}") String rememberMeKey,
                                           @Value ("${discodeit.security.remember-me.token-validity-seconds}")
                                           int rememberValiditySeconds) throws Exception {
        http
                .csrf(csrf -> csrf
                                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                                .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler()))
                // formLogin 흐름은 그대로, 처리 URL과 성공/실패 응답만 교체
                                .formLogin(login -> login
                                        .loginProcessingUrl("/api/auth/login")
                                        .successHandler(loginSuccessHandler)
                                        .failureHandler(loginFailureHandler)
                )
                //로그아웃: 처리 URL 변경, 성공 시 리다이렉트 대신 204
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                // 아래 요청 외에는 모두 로그인 필요
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf-token").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/users").permitAll()
                //회원가입
                        .requestMatchers("/api/auth/login", "/api/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.GET, "/", "/index.html", "/favicon.ico", "/assets/**").permitAll()
                        // API 문서
                        .requestMatchers("/swagger-ui/**", ".swagger-ui.html", "/v3/api-docs/**").permitAll()
                        // Actuator: 상태 확인만 공개, 나머지(metrics, loggers 등)는 관리자만
                        .requestMatchers("/actuator/health", "/actuator/health/**","/actuator/info").permitAll()
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        //스프링 기본 에러 응답
                        .requestMatchers("/errror").permitAll()
                        .anyRequest().authenticated())
                // 로그인 안 함 -> 401, 권한 없음 -> 403 (리다이렉트 대신 상태 코드)
                .exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                        .accessDeniedHandler(accessDeniedHandler))
                        // 같은 계정 동시 로그인 1개만 허용 (새로 로그인하면 이전 세션 만회)
                        .sessionManagement(management -> management
                                .sessionConcurrency(concurrency -> concurrency
                                        .maximumSessions(1)
                                        .sessionRegistry(sessionRegistry)
                // 만료된 세션으로 요청하면 401 (기본값은 안내 문구를 200으로 응답)
                        .expiredSessionStrategy(event -> event.getResponse().setStatus(HttpStatus.UNAUTHORIZED.value()))))
                // 로그인 유지: remember-me=true로 로그인하면 세션이 사라져도 쿠키로 자동 재로그인
                .rememberMe(rememberMe -> rememberMe.key(rememberMeKey)
                        .tokenValiditySeconds(rememberValiditySeconds).userDetailsService(userDetailsService));
        return http.build();
    }
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // 관리자 -> 채널 매니저 -> 일반 사용자
    @Bean
    public RoleHierarchy roleHierarchy() {
        return RoleHierarchyImpl.withDefaultRolePrefix()
                .role("ADMIN").implies("CHANNEL_MANAGER")
                .role("CHANNEL_MANAGER").implies("USER")
                .build();
    }

    // @PreAuthorize 에서도 권한 계층이 적용되게 함
    @Bean
    static MethodSecurityExpressionHandler methodSecurityExpressionHandler(RoleHierarchy roleHierarchy) {
        DefaultMethodSecurityExpressionHandler handler = new DefaultMethodSecurityExpressionHandler();
        handler.setRoleHierarchy(roleHierarchy);
        return handler;
    }

    // 로그인 중인 사용자와 세션을 기록하는 장부
    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    // 로그아웃 등으로 HttpSession이 끝나면 SessionRegistry 에서도 자동으로 정리되게 함
    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

}
