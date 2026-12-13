package com.sprint.mission.discodeit.core.domain.user;

import com.sprint.mission.discodeit.core.domain.base.BaseUpdatableEntity;
import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import lombok.*;

import java.util.*;

@Entity
@Table(name = "users")
@ToString(onlyExplicitlyIncluded = true)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseUpdatableEntity {
    @ToString.Include
    @Column(nullable = false, unique = true, length = 50)
    private String username;
    @Column(nullable = false, unique = true, length = 100)
    private String email;
    @Column(nullable = false, length = 60)
    private String password;

    @ToString.Include
    @Column(name = "profile_id", unique = true)
    private UUID profileId;

    @Column(nullable = false, length = 20)
    private Role role;

    public static User createUser(
            String username,
            String email,
            String password,
            @Nullable UUID profileId
    ) {
        return new User(username, email, password, profileId, Role.USER);
    }

    public static User createAdmin(
            String username,
            String email,
            String password
    ) {
        return new User(username, email, password, null, Role.ADMIN);
    }

    private User(String username, String email, String password, @Nullable UUID profileId, Role role) {
        super();
        if (Objects.isNull(username) || Objects.isNull(email) || Objects.isNull(password)) {
            Map<String, Object> details = new HashMap<>();
            details.put("username", username);
            details.put("email", email);
            details.put("password", password);

            throw new UserException(UserExceptionType.USER_MISSING_UPSERT_ARGUMENT, details);
        }
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
        this.profileId = profileId;
    }

    public User update(String username, String email, String password) {
        assignIfNotNull(username, () -> this.username = username);
        assignIfNotNull(email, () -> this.email = email);
        assignIfNotNull(password, () -> this.password = password);
        return this;
    }


    private <T> void assignIfNotNull(T t, Runnable runnable) {
        if (Objects.nonNull(t)) {
            runnable.run();
        }
    }

    public User updateRole(Role role) {
        this.role = role;
        return this;
    }

    public Optional<UUID> findProfileId() {
        return Optional.ofNullable(profileId);
    }

    public Optional<UUID> changeProfile(@Nullable UUID newProfileId) {
        if (Objects.isNull(newProfileId)) {
            return Optional.empty();
        }
        UUID replaced = this.profileId;
        this.profileId = newProfileId;
        return Optional.ofNullable(replaced);
    }

    public String getRoleValue() {
        return this.role.toString();
    }
}
