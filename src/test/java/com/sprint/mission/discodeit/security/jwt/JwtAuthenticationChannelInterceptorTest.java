package com.sprint.mission.discodeit.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationChannelInterceptorTest {

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private JwtRegistry jwtRegistry;

    @Mock
    private UserDetailsService userDetailsService;

    @InjectMocks
    private JwtAuthenticationChannelInterceptor interceptor;

    private final MessageChannel channel = mock(MessageChannel.class);

    @Test
    @DisplayName("CONNECT 프레임의 토큰이 유효하면 인증 정보를 accessor에 저장한다")
    void connect_ValidToken_SetsUser() {
        // given
        Message<byte[]> message = stompMessage(StompCommand.CONNECT, "Bearer valid-token");
        UserDetails userDetails = User.withUsername("alice").password("pw").roles("USER").build();
        given(tokenProvider.validateAccessToken("valid-token")).willReturn(true);
        given(jwtRegistry.hasActiveJwtInformationByAccessToken("valid-token")).willReturn(true);
        given(tokenProvider.getUsernameFromToken("valid-token")).willReturn("alice");
        given(userDetailsService.loadUserByUsername("alice")).willReturn(userDetails);

        // when
        Message<?> result = interceptor.preSend(message, channel);

        // then
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(result, StompHeaderAccessor.class);
        assertThat(accessor.getUser()).isNotNull();
        assertThat(accessor.getUser().getName()).isEqualTo("alice");
    }

    @Test
    @DisplayName("CONNECT 프레임의 토큰이 유효하지 않으면 예외를 던진다")
    void connect_InvalidToken_Throws() {
        // given
        Message<byte[]> message = stompMessage(StompCommand.CONNECT, "Bearer bad-token");
        given(tokenProvider.validateAccessToken("bad-token")).willReturn(false);

        // when & then
        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    @DisplayName("CONNECT 프레임에 토큰이 없으면 예외를 던진다")
    void connect_NoToken_Throws() {
        // given
        Message<byte[]> message = stompMessage(StompCommand.CONNECT, null);

        // when & then
        assertThatThrownBy(() -> interceptor.preSend(message, channel))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    @DisplayName("CONNECT가 아닌 프레임은 토큰을 검사하지 않고 통과시킨다")
    void send_NotConnect_PassesThrough() {
        // given
        Message<byte[]> message = stompMessage(StompCommand.SEND, null);

        // when
        Message<?> result = interceptor.preSend(message, channel);

        // then
        assertThat(result).isSameAs(message);
        verifyNoInteractions(tokenProvider, jwtRegistry, userDetailsService);
    }

    /** 테스트용 STOMP 메시지를 만든다. leaveMutable(true)여야 인터셉터가 setUser로 헤더를 바꿀 수 있다. */
    private Message<byte[]> stompMessage(StompCommand command, String authorization) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        if (authorization != null) {
            accessor.addNativeHeader("Authorization", authorization);
        }
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}