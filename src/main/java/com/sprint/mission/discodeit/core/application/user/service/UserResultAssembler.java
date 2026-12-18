package com.sprint.mission.discodeit.core.application.user.service;

import com.sprint.mission.discodeit.core.application.binarycontent.port.out.BinaryContentPort;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserResult;
import com.sprint.mission.discodeit.core.application.user.port.out.UserSessionPort;
import com.sprint.mission.discodeit.core.common.assembler.ResultAssembler;
import com.sprint.mission.discodeit.core.domain.binaryContent.BinaryContent;
import com.sprint.mission.discodeit.core.domain.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class UserResultAssembler implements ResultAssembler<User, UserResult> {
    private final BinaryContentPort binaryContents;
    private final UserSessionPort userSessions;

    @Override
    public List<UserResult> toResults(List<User> users) {
        if (users.isEmpty()) {
            return List.of();
        }

        Map<UUID, BinaryContent> profilesById = findProfilesById(users);
        return users.stream()
                .map(user -> UserResult.from(
                        user,
                        Objects.nonNull(user.getProfileId())
                                ? profilesById.get(user.getProfileId())
                                : null,
                        userSessions.isOnline(user.getId())
                ))
                .toList();
    }

    private Map<UUID, BinaryContent> findProfilesById(List<User> users) {
        List<UUID> profileIds = users.stream()
                .map(User::getProfileId)
                .filter(Objects::nonNull)
                .toList();
        if (profileIds.isEmpty()) {
            return Collections.emptyMap();
        }

        return binaryContents.findAllById(profileIds).stream()
                .collect(Collectors.toMap(BinaryContent::getId, Function.identity()));
    }
}
