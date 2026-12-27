package com.sprint.mission.discodeit.common.config;

import com.sprint.mission.discodeit.auth.adapter.security.jwt.JwtAuthenticationChannelInterceptor;
import com.sprint.mission.discodeit.common.websocket.WebSocketDestination;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.security.messaging.access.intercept.AuthorizationChannelInterceptor;
import org.springframework.security.messaging.access.intercept.MessageMatcherDelegatingAuthorizationManager;
import org.springframework.security.messaging.context.SecurityContextChannelInterceptor;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

  private final JwtAuthenticationChannelInterceptor jwtInterceptor;

  @Override
  public void configureMessageBroker(MessageBrokerRegistry registry) {
    registry.enableSimpleBroker(WebSocketDestination.SUBSCRIBE_PREFIX);
    registry.setApplicationDestinationPrefixes(WebSocketDestination.PUBLISH_PREFIX);
  }

  @Override
  public void registerStompEndpoints(StompEndpointRegistry registry) {
    registry.addEndpoint(WebSocketDestination.ENDPOINT).withSockJS();
  }

  @Override
  public void configureClientInboundChannel(
      ChannelRegistration registration
  ) {
    registration.interceptors(
        jwtInterceptor,
        new SecurityContextChannelInterceptor(),
        authorizationChannelInterceptor()
    );
  }

  private AuthorizationChannelInterceptor authorizationChannelInterceptor() {

    var manager = MessageMatcherDelegatingAuthorizationManager.builder()
        .simpDestMatchers(WebSocketDestination.PUBLISH_MESSAGES)
        .hasAnyRole("USER", "CHANNEL_MANAGER", "ADMIN")
        .simpSubscribeDestMatchers(WebSocketDestination.SUBSCRIBE_CHANNEL_MESSAGES)
        .hasAnyRole("USER", "CHANNEL_MANAGER", "ADMIN")
        .simpTypeMatchers(SimpMessageType.MESSAGE, SimpMessageType.SUBSCRIBE)
        .denyAll()
        .anyMessage().authenticated().build();
    return new AuthorizationChannelInterceptor(manager);
  }
}
