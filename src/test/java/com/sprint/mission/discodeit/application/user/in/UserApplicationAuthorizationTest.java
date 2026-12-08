package com.sprint.mission.discodeit.application.user.in;

import com.sprint.mission.discodeit.adapter.in.web.common.security.MethodSecurityTestConfig;
import com.sprint.mission.discodeit.core.application.binarycontent.port.out.BinaryContentEventPublisher;
import com.sprint.mission.discodeit.core.application.binarycontent.port.out.BinaryContentPort;
import com.sprint.mission.discodeit.core.application.binarycontent.port.out.BinaryContentStoragePort;
import com.sprint.mission.discodeit.core.application.readstatus.port.out.ReadStatusPort;
import com.sprint.mission.discodeit.core.application.user.port.in.UserUseCase;
import com.sprint.mission.discodeit.core.application.user.port.out.AuthenticationTokenPort;
import com.sprint.mission.discodeit.core.application.user.port.out.UserPort;
import com.sprint.mission.discodeit.core.application.user.port.out.UserSessionPort;
import com.sprint.mission.discodeit.core.application.user.service.UserApplication;
import com.sprint.mission.discodeit.core.application.user.service.UserResultAssembler;
import com.sprint.mission.discodeit.core.domain.user.Role;
import com.sprint.mission.discodeit.core.domain.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.Optional;
import java.util.UUID;

import static com.sprint.mission.discodeit.adapter.in.web.common.security.MethodSecurityTestConfig.authenticateAsUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@SpringJUnitConfig({MethodSecurityTestConfig.class, UserApplication.class, UserResultAssembler.class})
@MockitoBean(types = {ReadStatusPort.class, BinaryContentPort.class, BinaryContentStoragePort.class, UserSessionPort.class,
        AuthenticationTokenPort.class, PasswordEncoder.class, BinaryContentEventPublisher.class})
class UserApplicationAuthorizationTest {
    @Autowired
    private UserUseCase application;

    @MockitoBean
    private UserPort users;

    private final UUID userId = UUID.randomUUID();

    @Test
    void patchUserInfoAllowsOwnAccount() {
        authenticateAsUser(userId);
        when(users.get(userId)).thenReturn(User.createUser("user", "user@example.com", "password", null));

        assertThat(application.patchUserInfo(userId, "updated", null, null, null).username())
                .isEqualTo("updated");
    }

    @Test
    void patchUserInfoDeniesAnotherAccount() {
        authenticateAsUser(userId);
        UUID otherUserId = UUID.randomUUID();

        assertThatThrownBy(() -> application.patchUserInfo(otherUserId, "updated", null, null, null))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(users);
    }

    @Test
    void deleteAccountAllowsOwnAccount() {
        authenticateAsUser(userId);
        User deleting = User.createUser("user", "user@example.com", "password", null);
        when(users.findById(userId)).thenReturn(Optional.of(deleting));

        application.deleteAccount(userId);

        verify(users).delete(deleting);
    }

    @Test
    void deleteAccountDeniesAnotherAccount() {
        authenticateAsUser(userId);
        UUID otherUserId = UUID.randomUUID();

        assertThatThrownBy(() -> application.deleteAccount(otherUserId))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(users);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateUserRoleAllowsAdmin() {
        when(users.get(userId)).thenReturn(User.createUser("user", "user@example.com", "password", null));

        assertThat(application.updateUserRole(userId, Role.CHANNEL_MANAGER).role())
                .isEqualTo(Role.CHANNEL_MANAGER.name());
    }

    @Test
    @WithMockUser(roles = "USER")
    void updateUserRoleDeniesUser() {
        assertThatThrownBy(() -> application.updateUserRole(userId, Role.CHANNEL_MANAGER))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(users);
    }
}
