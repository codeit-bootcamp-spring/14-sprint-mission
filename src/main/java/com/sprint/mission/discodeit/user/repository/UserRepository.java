package com.sprint.mission.discodeit.user.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.sprint.mission.discodeit.user.domain.Role;
import com.sprint.mission.discodeit.user.domain.User;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByUserName(String userName);

    Optional<User> findByEmail(String email);

    @Override
    @EntityGraph(attributePaths = {"profile"})
    List<User> findAll();

    boolean existsByRole(Role role);

    Role Role(Role role);

    List<User> findAllByRole(Role role);
}
