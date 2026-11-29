package com.sprint.mission.discodeit.adapter.in.web.common.security;

import com.sprint.mission.discodeit.adapter.in.web.common.security.principal.CustomUserDetails;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserResult;
import com.sprint.mission.discodeit.core.domain.user.Role;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.access.expression.method.MethodSecurityExpressionHandler;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authorization.AuthorizationManagerFactory;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.TestSecurityContextHolder;

import java.util.UUID;

@TestConfiguration(proxyBeanMethods = false)
@EnableMethodSecurity
public class MethodSecurityTestConfig {
    @Bean
    RoleHierarchy roleHierarchy() {
        return new SecurityConfig().roleHierarchy();
    }

    @Bean
    static AuthorizationManagerFactory<MethodInvocation> authorizationManagerFactory(RoleHierarchy roleHierarchy) {
        return SecurityConfig.authorizationManagerFactory(roleHierarchy);
    }

    @Bean
    static MethodSecurityExpressionHandler methodSecurityExpressionHandler(
            AuthorizationManagerFactory<MethodInvocation> factory) {
        return SecurityConfig.methodSecurityExpressionHandler(factory);
    }

    public static void authenticateAsUser(UUID userId) {
        UserResult user = new UserResult(userId, "user", "user@example.com", null, false, Role.USER.name());
        CustomUserDetails principal = new CustomUserDetails(user, null);
        TestSecurityContextHolder.setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
    }
}
