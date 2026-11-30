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
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.exception.userstatus.UserStatusNotFoundException;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.service.IService.UserService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
    private final BinaryContentStorage binaryContentStorage;
    private final UserStatusRepository userStatusRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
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
            binaryContentStorage.put(profile.getId(), profileRequest.bytes());
        }

        String encodedPassword = passwordEncoder.encode(userRequest.password());
        User user = userRequest.toEntity(profile, encodedPassword);
        userRepository.save(user);

        UserStatus userStatus = new UserStatus(user, Instant.now());
        userStatusRepository.save(userStatus);

        boolean online = userStatus.isOnline();
        log.info("유저 생성 완료: userId={}, email={}", user.getId(), user.getEmail());
        return UserResponseDto.from(user, online);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponseDto read(UUID id) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new UserNotFoundException(id));

        UserStatus userStatus = userStatusRepository.findByUser_Id(id)
            .orElseThrow(() -> UserStatusNotFoundException.byUserId(user.getId()));

        boolean online = userStatus.isOnline();
        return UserResponseDto.from(user, online);
    }

    @Override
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

            if (oldProfile != null) {
                binaryContentStorage.delete(oldProfile.getId()); // 실제 파일 삭제
                binaryContentRepository.delete(oldProfile);      // DB 레코드도 삭제
                log.debug("기존 프로필 이미지 삭제: binaryContentId={}", oldProfile.getId());
            }
        }

        UserStatus userStatus = userStatusRepository.findByUser_Id(id)
            .orElseThrow(() -> UserStatusNotFoundException.byUserId(user.getId()));

        boolean online = userStatus.isOnline();
        log.info("유저 수정 완료: userId={}", user.getId());
        return UserResponseDto.from(user, online);
    }

    @Override
    public void delete(UUID id) {
        log.debug("유저 삭제 요청: id={}", id);
        User user = userRepository.findById(id)
            .orElseThrow(() -> {
                log.warn("존재하지 않는 유저 삭제 시도 : userId={}", id);
                return new UserNotFoundException(id);
            });
        BinaryContent profile = user.getProfile(); // 유저 삭제 전에 미리 참조 잡아둠

        userRepository.deleteById(id);   // FK 참조 끊기(유저 먼저 삭제)

        if (profile != null) {
            binaryContentStorage.delete(profile.getId());
            binaryContentRepository.delete(profile);
        }
        log.info("유저 삭제 성공: userId={}", id);

    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDto> readAll() {
        return userRepository.findAll().stream()
            .map(user -> {
                UserStatus userStatus = userStatusRepository.findByUser_Id(user.getId())
                    .orElseThrow(() -> UserStatusNotFoundException.byUserId(user.getId()));
                boolean online = userStatus.isOnline();
                return UserResponseDto.from(user, online);
            })
            .toList();
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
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

        boolean online = userStatusRepository.findByUser_Id(user.getId())
            .map(UserStatus::isOnline)
            .orElse(false);
        return toResponse(user);
    }

    private UserResponseDto toResponse(User user) {
        boolean online = userStatusRepository.findByUser_Id(user.getId())
            .map(UserStatus::isOnline)
            .orElse(false);
        return UserResponseDto.from(user, online);
    }
}
