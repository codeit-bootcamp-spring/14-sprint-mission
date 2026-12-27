package com.sprint.mission.discodeit.common.config;

import com.sprint.mission.discodeit.auth.adapter.security.CustomFailureHandler;
import com.sprint.mission.discodeit.auth.adapter.security.CustomUserDetailsService;
import com.sprint.mission.discodeit.auth.adapter.security.JwtCustomSuccessHandler;
import com.sprint.mission.discodeit.auth.adapter.security.jwt.JwtAuthenticationFilter;
import com.sprint.mission.discodeit.auth.adapter.security.jwt.JwtLogoutHandler;
import com.sprint.mission.discodeit.auth.adapter.security.jwt.JwtTokenProvider;
import com.sprint.mission.discodeit.auth.application.provided.JwtRegistry;
import com.sprint.mission.discodeit.user.domain.Role;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {


  /*
   * https://docs.spring.io/spring-security/reference/7.1/servlet/exploits/csrf.html#csrf-integration-javascript-spa
   *
   *csrf((csrf) -> csrf
   *   .csrfTokenRepository(new HttpSessionCsrfTokenRepository())
   *    기본 저장소
   *	.csrfTokenRepository(CookieCsrfTokenRepository
   *  .withHttpOnlyFalse())
   * */

  @Bean
  @Order(2)
  public SecurityFilterChain filterChain(
      HttpSecurity http,
      JwtCustomSuccessHandler successHandler,
      CustomFailureHandler failureHandler,
      CustomUserDetailsService userDetailsService,
      JwtTokenProvider tokenProvider,
      JwtLogoutHandler jwtLogoutHandler,
      JwtRegistry jwtRegistry)
      throws Exception {

    http.csrf(CsrfConfigurer::spa)
        .formLogin(form -> form.loginProcessingUrl("/api/auth/login")
            .successHandler(successHandler)
            .failureHandler(failureHandler))
        .logout(logout -> logout.logoutUrl("/api/auth/logout")
            .addLogoutHandler(jwtLogoutHandler)
            .logoutSuccessHandler(
                new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)));

    http.sessionManagement(session -> session
        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
    );

    http.authorizeHttpRequests(auth ->
            auth.requestMatchers("/ws", "/ws/**")
                .permitAll()
                .requestMatchers(HttpMethod.GET,
                    "/",
                    "/index.html",
                    "/favicon.ico",
                    "/assets/**",
                    "/api/auth/csrf-token")
                .permitAll()
                .requestMatchers(HttpMethod.POST,
                    "/api/users",
                    "/api/auth/login",
                    "/api/auth/logout",
                    "/api/auth/refresh")
                .permitAll()
                .requestMatchers("/actuator/**")
                .hasRole("ADMIN")
                .requestMatchers("/api/**")
                .authenticated()
                .anyRequest().denyAll())
        .exceptionHandling(e -> e.defaultAuthenticationEntryPointFor(
            new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
            PathPatternRequestMatcher.withDefaults().matcher("/api/**")));

    http.addFilterBefore(
        new JwtAuthenticationFilter(tokenProvider, userDetailsService, jwtRegistry),
        UsernamePasswordAuthenticationFilter.class);

    return http.build();
  }


  @Bean
  public RoleHierarchy roleHierarchy() {
    return RoleHierarchyImpl.withDefaultRolePrefix()
        .role(Role.ADMIN.name()).implies(Role.CHANNEL_MANAGER.name())
        .role(Role.CHANNEL_MANAGER.name()).implies(Role.USER.name())
        .build();
  }

  /*SimpleUrlLogoutSuccessHandler 의 onLogoutSuccess 서버가 targetUrl 지정
		this.redirectStrategy.sendRedirect(request, response, targetUrl);
	}
  * */

  /*
  * HttpStatusReturnLogoutSuccessHandler의 onLogoutSuccess 서버는 상태만 반환
 	@Override
	public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response,
			@Nullable Authentication authentication) throws IOException {
		response.setStatus(this.httpStatusToReturn.value());
		response.getWriter().flush();
	}

   */


}
