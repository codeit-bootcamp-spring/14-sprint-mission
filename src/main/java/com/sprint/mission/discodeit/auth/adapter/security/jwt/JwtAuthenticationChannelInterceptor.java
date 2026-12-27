package com.sprint.mission.discodeit.auth.adapter.security.jwt;

import com.sprint.mission.discodeit.auth.adapter.security.CustomUserDetailsService;
import com.sprint.mission.discodeit.auth.adapter.security.jwt.JwtTokenProvider.TokenUse;
import com.sprint.mission.discodeit.auth.application.provided.JwtRegistry;
import com.sprint.mission.discodeit.common.exception.DiscodeitRuntimeException;
import com.sprint.mission.discodeit.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationChannelInterceptor implements ChannelInterceptor {

  private final JwtTokenProvider tokenProvider;
  private final JwtRegistry jwtRegistry;
  private final CustomUserDetailsService userDetailsService;

  @Override
  public Message<?> preSend(Message<?> message, MessageChannel channel) {
    StompHeaderAccessor accessor = StompHeaderAccessor.getAccessor(message,
        StompHeaderAccessor.class);

    if (accessor == null || accessor.getCommand() != StompCommand.CONNECT) {
      return message;
    }
    String header = accessor.getFirstNativeHeader("Authorization");

    if (header == null || !header.startsWith("Bearer ")) {
      throw new DiscodeitRuntimeException(ErrorCode.INVALID_INFO);
    }

    String token = header.substring(7);

    var userId = tokenProvider.verify(
        token, TokenUse.ACCESS
    );

    if (!jwtRegistry.hasActiveJwtInformationByAccessToken(userId, token)) {
      throw new DiscodeitRuntimeException(ErrorCode.INVALID_JWT);
    }

    var user = userDetailsService.loadUserById(userId);

    var authentication = UsernamePasswordAuthenticationToken.authenticated(
        user,
        null,
        user.getAuthorities()
    );

    accessor.setUser(authentication);
    
    return message;
  }

}
