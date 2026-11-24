package com.sprint.mission.discodeit.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.sprint.mission.discodeit.user.domain.Role;
import com.sprint.mission.discodeit.user.domain.User;
import com.sprint.mission.discodeit.user.domain.UserStatus;
import com.sprint.mission.discodeit.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${discodeit.admin.username}")
    private String username;

    @Value("${discodeit.admin.email}")
    private String email;

    @Value("${discodeit.admin.password}")
    private String password;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }

        User admin = User.create(username, email, passwordEncoder.encode(password));
        admin.updateRole(Role.ADMIN);

        UserStatus userStatus = UserStatus.create(admin);
        admin.updateUserStatus(userStatus);

        userRepository.save(admin);
        log.info("어드민 계정 초기화 완료 - username = {}", username);
    }
}
