package com.sprint.mission.discodeit.adapter.in.web.common.security;

import com.sprint.mission.discodeit.adapter.in.web.common.security.principal.CustomUserDetailService;
import com.sprint.mission.discodeit.adapter.in.web.common.security.principal.CustomUserDetails;
import com.sprint.mission.discodeit.core.application.binarycontent.port.out.BinaryContentPort;
import com.sprint.mission.discodeit.core.application.user.port.out.UserPort;
import com.sprint.mission.discodeit.core.application.user.port.out.UserSessionPort;
import com.sprint.mission.discodeit.core.application.user.service.UserAuthenticationApplication;
import com.sprint.mission.discodeit.core.application.user.service.UserResultAssembler;
import com.sprint.mission.discodeit.core.domain.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CustomUserDetailServiceTest {
    @Test
    void authenticatesUsingTheStoredPasswordHash() {
        var passwordEncoder = new BCryptPasswordEncoder();
        String username = "test-user";
        String password = "test-password";
        User user = User.createUser(username, "test@example.com", passwordEncoder.encode(password), null);
        UserPort users = mock(UserPort.class);
        when(users.findByUsername(username)).thenReturn(Optional.of(user));

        var useCase = new UserAuthenticationApplication(users, userResultAssembler());
        var provider = new DaoAuthenticationProvider(new CustomUserDetailService(useCase));
        provider.setPasswordEncoder(passwordEncoder);
        var authenticationManager = new ProviderManager(provider);

        var authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(username, password));

        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getCredentials()).isNull();
        assertThat(authentication.getPrincipal()).isInstanceOfSatisfying(CustomUserDetails.class, principal -> {
            assertThat(principal.getUserId()).isEqualTo(user.getId());
            assertThat(principal.getPassword()).isNull();
        });
        assertThatThrownBy(() -> authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(username, "wrong-password")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void treatsAnUnknownUsernameAsBadCredentials() {
        String username = "unknown-user";
        UserPort users = mock(UserPort.class);
        when(users.findByUsername(username)).thenReturn(Optional.empty());

        var useCase = new UserAuthenticationApplication(users, userResultAssembler());
        var provider = new DaoAuthenticationProvider(new CustomUserDetailService(useCase));
        provider.setPasswordEncoder(new BCryptPasswordEncoder());

        assertThatThrownBy(() -> provider.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(username, "test-password")))
                .isExactlyInstanceOf(BadCredentialsException.class);
    }

    private UserResultAssembler userResultAssembler() {
        return new UserResultAssembler(mock(BinaryContentPort.class), mock(UserSessionPort.class));
    }
}
