package com.sprint.mission.discodeit.core.application.user.service;

import com.sprint.mission.discodeit.core.application.binarycontent.port.in.dto.request.CreateBinaryContentCommand;
import com.sprint.mission.discodeit.core.application.binarycontent.port.out.BinaryContentEventPublisher;
import com.sprint.mission.discodeit.core.application.binarycontent.port.out.BinaryContentPort;
import com.sprint.mission.discodeit.core.application.user.event.RoleUpdatedEvent;
import com.sprint.mission.discodeit.core.application.user.port.in.RefreshTokenUseCase;
import com.sprint.mission.discodeit.core.application.user.port.in.UserUseCase;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.JwtResult;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserResult;
import com.sprint.mission.discodeit.core.application.user.port.out.AuthenticationTokenPort;
import com.sprint.mission.discodeit.core.application.user.port.out.UserEventPublisher;
import com.sprint.mission.discodeit.core.application.user.port.out.UserPort;
import com.sprint.mission.discodeit.core.application.user.port.out.UserSessionPort;
import com.sprint.mission.discodeit.core.common.annotation.ApplicationService;
import com.sprint.mission.discodeit.core.common.log.MutationLog;
import com.sprint.mission.discodeit.core.domain.binaryContent.BinaryContent;
import com.sprint.mission.discodeit.core.application.binarycontent.event.BinaryContentCreatedEvent;
import com.sprint.mission.discodeit.core.application.readstatus.port.out.ReadStatusPort;
import com.sprint.mission.discodeit.core.domain.user.*;
import jakarta.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@ApplicationService
@RequiredArgsConstructor
public class UserApplication implements UserUseCase, RefreshTokenUseCase {
    private final UserPort users;
    private final BinaryContentPort binaryContents;
    private final ReadStatusPort readStatuses;
    private final UserSessionPort userSessions;
    private final UserResultAssembler userResultAssembler;
    private final AuthenticationTokenPort authenticationTokenPort;
    private final PasswordEncoder passwordEncoder;

    private final BinaryContentEventPublisher binaryContentEventPublisher;
    private final UserEventPublisher userEventPublisher;

    @Transactional
    @CacheEvict(value = "users", key = "'all'")
    public UserResult createAccount(
            String username,
            String email,
            String password,
            CreateBinaryContentCommand createProfileCommand
    ) {
        if (users.existsByUsernameOrEmail(username, email)) {
            throw new UserException(UserExceptionType.USER_UNIQUE_FIELD_CONFLICT,
                    Map.of("username", username, "email", email));
        }

        BinaryContent createdProfile = createNewProfile(createProfileCommand);
        User createdUser = createNewUser(username, email, password, createdProfile);
        log.info("[UserApplication.createAccount]: userId={}", createdUser.getId());
        return userResultAssembler.toResult(createdUser);
    }

    private BinaryContent createNewProfile(CreateBinaryContentCommand command) {
        if (Objects.isNull(command)) {
            return null;
        }

        BinaryContent creatingProfile = BinaryContent.of(
                command.fileName(),
                command.contentType(),
                command.content()
        );
        BinaryContent createdProfile = binaryContents.save(creatingProfile);

        binaryContentEventPublisher.publish(
                BinaryContentCreatedEvent.of(
                        createdProfile.getId(),
                        command.content()
                )
        );
        return createdProfile;
    }

    private User createNewUser(String username, String email, String password, BinaryContent profile) {
        String encodedPassword = passwordEncoder.encode(password);
        UUID profileId = Objects.nonNull(profile)
                ? profile.getId()
                : null;

        return users.save(
                User.createUser(
                        username,
                        email,
                        encodedPassword,
                        profileId
                )
        );
    }

    @Cacheable(value = "users", key = "#id")
    @Transactional
    public UserResult getUser(UUID id) {
        User found = users.get(id);
        return userResultAssembler.toResult(found);
    }

    @Cacheable(value = "users", key = "'all'")
    @Transactional
    public List<UserResult> getAllUsers() {
        return userResultAssembler.toResults(users.findAll());
    }

    @PreAuthorize("principal.userId == #id")
    @Transactional
    @CachePut(value = "users", key = "#id")
    @CacheEvict(value = "users", key = "'all'")
    public UserResult patchUserInfo(UUID id,
                                    @Nullable String username,
                                    @Nullable String email,
                                    @Nullable String password,
                                    @Nullable CreateBinaryContentCommand createProfileCommand) {
        if (username != null && users.existsByUsernameAndIdNot(username, id)) {
            throw new UserException(UserExceptionType.USER_UNIQUE_FIELD_CONFLICT,
                    Map.of("username", username, "id", id));
        }
        if (email != null && users.existsByEmailAndIdNot(email, id)) {
            throw new UserException(UserExceptionType.USER_UNIQUE_FIELD_CONFLICT,
                    Map.of("email", email, "id", id));
        }

        UUID newProfileId = Objects.nonNull(createProfileCommand)
                ? createNewProfile(createProfileCommand).getId()
                : null;
        String newEncodedPassword = Objects.nonNull(password)
                ? passwordEncoder.encode(password)
                : null;
        User updating = users.get(id);
        updating.update(username, email, newEncodedPassword);
        updating.changeProfile(newProfileId)
                .ifPresent(binaryContents::deleteById);

        log.info("[UserApplication.patchUserInfo]: userId={}", updating.getId());
        return userResultAssembler.toResult(updating);
    }

    @PreAuthorize("principal.userId == #id")
    @MutationLog
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "users", key = "#id"),
            @CacheEvict(value = "users", key = "'all'")
    })
    public void deleteAccount(UUID id) {
        User deleting = users.findById(id).orElseThrow(() ->
                new UserException(UserExceptionType.USER_NOT_FOUND, Map.of("id", id)));

        deleting.findProfileId()
                .ifPresent(binaryContents::deleteById);
        readStatuses.deleteAllByUserId(id);
        users.delete(deleting);
        userSessions.expireSessions(id);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    @CachePut(value = "users", key = "#userId")
    @CacheEvict(value = "users", key = "'all'")
    @Override
    public UserResult updateUserRole(UUID userId, Role role) {
        User found = users.get(userId);
        String oldRole = found.getRoleValue();
        User updated = found.updateRole(role);
        String newRole = updated.getRoleValue();

        userSessions.expireSessions(updated.getId());
        userEventPublisher.publish(RoleUpdatedEvent.of(updated.getId(), oldRole, newRole));
        return userResultAssembler.toResult(updated);
    }

    @Transactional
    @CacheEvict(value = "users", key = "'all'")
    @Override
    public void createBootstrapAdmin(String username, String email, String password) {
        if (users.existsByRole(Role.ADMIN)) {
            return;
        }
        if (users.existsByUsernameOrEmail(username, email)) {
            throw new UserException(UserExceptionType.USER_UNIQUE_FIELD_CONFLICT,
                    Map.of("username", username, "email", email));
        }
        String encodedPassword = passwordEncoder.encode(password);
        User admin = User.createAdmin(username, email, encodedPassword);
        users.save(admin);
    }

    @Override
    public JwtResult refreshToken(String refreshToken) {
        return JwtResult.of(authenticationTokenPort.refresh(refreshToken));
    }
}
