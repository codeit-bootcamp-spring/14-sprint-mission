package com.sprint.mission.discodeit.config;

import com.sprint.mission.discodeit.entity.Role;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 애플리케이션이 시작될 떼 ADMIN 계정이 없으면 하나 만들어 둡니다.
 */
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

    @Transactional
    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            log.info("ADMIN 계정이 이미 있어 초기화를 건너뜁니다.");
            return;
        }

        User amdin = new User(username, email, passwordEncoder.encode(password), null);
        amdin.updateRole(Role.ADMIN);
        userRepository.save(amdin);
        log.info("AMDIN 계정 초기화 완료: username={}", username);
    }
}
