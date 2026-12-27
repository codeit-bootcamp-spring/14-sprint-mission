package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.binarycontent.BinaryContentCreateRequestDto;
import com.sprint.mission.discodeit.dto.user.UserCreateRequestDto;
import com.sprint.mission.discodeit.dto.user.UserResponseDto;
import com.sprint.mission.discodeit.dto.user.UserRoleUpdateRequestDto;
import com.sprint.mission.discodeit.dto.user.UserUpdateRequestDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Role;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.event.BinaryContentCreatedEvent;
import com.sprint.mission.discodeit.event.BinaryContentDeletedEvent;
import com.sprint.mission.discodeit.event.RoleUpdatedEvent;
import com.sprint.mission.discodeit.event.SseEvent;
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.exception.userstatus.UserStatusNotFoundException;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.security.jwt.JwtRegistry;
import com.sprint.mission.discodeit.service.IService.UserService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class BasicUserService implements UserService {

    private final UserRepository userRepository;
    private final BinaryContentRepository binaryContentRepository;
    private final UserStatusRepository userStatusRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtRegistry jwtRegistry;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @CacheEvict(value = "users", allEntries = true)
    public UserResponseDto create(UserCreateRequestDto userRequest, BinaryContentCreateRequestDto profileRequest) {
        log.debug("유저 생성 요청: email={}, username={}", userRequest.email(), userRequest.username());
        if (userRepository.existsByEmail(userRequest.email())) {
            log.warn("이미 존재하는 이메일: email={}", userRequest.email());
            throw new UserAlreadyExistException("email", userRequest.email());
        }
        if (userRepository.existsByUsername(userRequest.username())) {
            log.warn("이미 존재하는 유저 이름: username={}", userRequest.username());
            throw new UserAlreadyExistException("username", userRequest.username());
        }

        BinaryContent profile = null;
        if (profileRequest != null) {
            profile = profileRequest.toEntity();
            binaryContentRepository.save(profile);
            // 파일 저장은 커밋 후 리스너가 처리
            eventPublisher.publishEvent(new BinaryContentCreatedEvent(profile.getId(), profileRequest.bytes()));
        }

        String encodedPassword = passwordEncoder.encode(userRequest.password());
        User user = userRequest.toEntity(profile, encodedPassword);
        userRepository.save(user);

        UserStatus userStatus = new UserStatus(user, Instant.now());
        userStatusRepository.save(userStatus);

        log.info("유저 생성 완료: userId={}, email={}", user.getId(), user.getEmail());

        UserResponseDto response = toResponse(user);
        eventPublisher.publishEvent(SseEvent.broadcast("users.created", response));
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponseDto read(UUID id) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new UserNotFoundException(id));
        return toResponse(user);
    }

    @Override
    @CacheEvict(value = "users", allEntries = true)
    public UserResponseDto update(UUID id, UserUpdateRequestDto requestDto, BinaryContentCreateRequestDto profileRequest) {
        log.debug("유저 수정 요청: userId={}", id);

        User user = userRepository.findById(id)
            .orElseThrow(() -> {
                log.warn("존재하지 않는 유저 수정 시도: userId={}", id);
                return new UserNotFoundException(id);
            });

        user.update(requestDto.newUsername(), requestDto.newEmail(), null);

        if (profileRequest != null) {
            BinaryContent oldProfile = user.getProfile();

            BinaryContent profile = profileRequest.toEntity();
            binaryContentRepository.save(profile);
            user.updateProfile(profile);
            // 새 프로필 파일은 커밋 후 리스너가 저장
            eventPublisher.publishEvent(new BinaryContentCreatedEvent(profile.getId(), profileRequest.bytes()));

            if (oldProfile != null) {
                binaryContentRepository.delete(oldProfile);
                // 기존 파일은 커밋 후 리스너가 삭제
                eventPublisher.publishEvent(new BinaryContentDeletedEvent(oldProfile.getId()));
                log.debug("기존 프로필 이미지 삭제 요청: binaryContentId={}", oldProfile.getId());
            }
        }

        log.info("유저 수정 완료: userId={}", user.getId());

        UserResponseDto response = toResponse(user);
        eventPublisher.publishEvent(SseEvent.broadcast("users.updated", response));
        return response;
    }

    @Override
    @CacheEvict(value = "users", allEntries = true)
    public void delete(UUID id) {
        log.debug("유저 삭제 요청: id={}", id);
        User user = userRepository.findById(id)
            .orElseThrow(() -> {
                log.warn("존재하지 않는 유저 삭제 시도 : userId={}", id);
                return new UserNotFoundException(id);
            });
        BinaryContent profile = user.getProfile();
        UserResponseDto response = toResponse(user);   // 삭제 전에 생성

        userRepository.deleteById(id);

        if (profile != null) {
            binaryContentRepository.delete(profile);
            eventPublisher.publishEvent(new BinaryContentDeletedEvent(profile.getId()));
        }

        jwtRegistry.invalidateJwtInformationByUserId(id);
        eventPublisher.publishEvent(SseEvent.broadcast("users.deleted", response));
        log.info("유저 삭제 성공: userId={}", id);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable("users")
    public List<UserResponseDto> readAll() {
        return userRepository.findAll().stream()
            .map(this::toResponse)
            .toList();
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(value = "users", allEntries = true)
    public UserResponseDto updateRole(UUID requesterId, UUID targetUserId, Role newRole) {
        User user = userRepository.findById(targetUserId)
            .orElseThrow(() -> new UserNotFoundException(targetUserId));

        Role oldRole = user.getRole();
        if (oldRole == newRole) {
            return toResponse(user);
        }

        user.updateRole(newRole);

        log.info("[ROLE_CHANGE] requesterId={}, targetUserId={}, {} -> {}",
            requesterId, targetUserId, oldRole, newRole);
        jwtRegistry.invalidateJwtInformationByUserId(targetUserId);
        eventPublisher.publishEvent(new RoleUpdatedEvent(targetUserId, oldRole, newRole));

        UserResponseDto response = toResponse(user);
        eventPublisher.publishEvent(SseEvent.broadcast("users.updated", response));
        return response;
    }

    private UserResponseDto toResponse(User user) {
        boolean online = jwtRegistry.hasActiveJwtInformationByUserId(user.getId());
        return UserResponseDto.from(user, online);
    }
}