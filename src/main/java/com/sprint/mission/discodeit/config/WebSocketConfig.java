package com.sprint.mission.discodeit.config;

import com.sprint.mission.discodeit.entity.Role;
import com.sprint.mission.discodeit.security.jwt.JwtAuthenticationChannelInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.messaging.access.intercept.AuthorizationChannelInterceptor;
import org.springframework.security.messaging.access.intercept.MessageAuthorizationContext;
import org.springframework.security.messaging.access.intercept.MessageMatcherDelegatingAuthorizationManager;
import org.springframework.security.messaging.context.SecurityContextChannelInterceptor;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtAuthenticationChannelInterceptor jwtAuthenticationChannelInterceptor;
    private final RoleHierarchy roleHierarchy;
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // 서버 -> 클라이언트: "/sub"로 시작하는 주소는 메모리 브로커가 구독자에게 배달한다.
        config.enableSimpleBroker("/sub");
        // 클라이언트 -> 서버: "/pub"로 시작하는 주소는 @MessageMapping 컨트롤러로 보낸다.
        config.setApplicationDestinationPrefixes("/pub");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // 클라이언트가 처음 연결하는 주소. 프론트엔드는 new SockJS("/ws")로 접속한다.
        registry.addEndpoint("/ws")
                .withSockJS();
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(jwtAuthenticationChannelInterceptor, new SecurityContextChannelInterceptor(),
                authorizationChannelInterceptor());
    }
    private AuthorizationChannelInterceptor authorizationChannelInterceptor() {
        AuthorityAuthorizationManager<MessageAuthorizationContext<?>> userRole = AuthorityAuthorizationManager.hasRole(Role.USER.name());
        userRole.setRoleHierarchy(roleHierarchy);

        return new AuthorizationChannelInterceptor(MessageMatcherDelegatingAuthorizationManager.builder()
                .anyMessage().access(userRole)
                .build());
    }
}
