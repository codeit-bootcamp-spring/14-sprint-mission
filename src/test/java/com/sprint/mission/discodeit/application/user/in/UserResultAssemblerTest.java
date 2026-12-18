package com.sprint.mission.discodeit.application.user.in;

import com.sprint.mission.discodeit.core.application.binarycontent.port.out.BinaryContentPort;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserResult;
import com.sprint.mission.discodeit.core.application.user.port.out.UserSessionPort;
import com.sprint.mission.discodeit.core.application.user.service.UserResultAssembler;
import com.sprint.mission.discodeit.core.domain.binaryContent.BinaryContent;
import com.sprint.mission.discodeit.core.domain.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserResultAssemblerTest {
    @Mock
    BinaryContentPort binaryContents;
    @Mock
    UserSessionPort userSessions;

    @InjectMocks
    UserResultAssembler assembler;

    @Test
    @DisplayName("빈 목록이 주어지면, 추가 조회 없이 빈 목록을 반환한다.")
    void givenEmptyUsers_whenToResults_thenReturnEmptyWithoutLookup() {
        List<UserResult> results = assembler.toResults(List.of());

        assertThat(results).isEmpty();
        verifyNoInteractions(binaryContents, userSessions);
    }

    @Test
    @DisplayName("프로필을 한 번에 조회해 입력 순서대로 각 User에 연결한다.")
    void givenUsersWithProfiles_whenToResults_thenFetchProfilesOnceInInputOrder() {
        // given
        BinaryContent firstProfile = createProfile("first.png");
        BinaryContent secondProfile = createProfile("second.png");
        User first = createUser("first", firstProfile.getId());
        User withoutProfile = createUser("noProfile", null);
        User second = createUser("second", secondProfile.getId());
        List<UUID> profileIds = List.of(firstProfile.getId(), secondProfile.getId());
        when(binaryContents.findAllById(profileIds)).thenReturn(List.of(secondProfile, firstProfile));
        when(userSessions.isOnline(first.getId())).thenReturn(true);

        // when
        List<UserResult> results = assembler.toResults(List.of(first, withoutProfile, second));

        // then
        assertThat(results).extracting(UserResult::id)
                .containsExactly(first.getId(), withoutProfile.getId(), second.getId());
        assertThat(results.get(0).binaryContentResult().id()).isEqualTo(firstProfile.getId());
        assertThat(results.get(1).binaryContentResult()).isNull();
        assertThat(results.get(2).binaryContentResult().id()).isEqualTo(secondProfile.getId());
        assertThat(results).extracting(UserResult::isOnline).containsExactly(true, false, false);
        verify(binaryContents, times(1)).findAllById(profileIds);
        verifyNoMoreInteractions(binaryContents);
    }

    @Test
    @DisplayName("프로필이 있는 User가 없으면, 프로필을 조회하지 않고 프로필을 null로 반환한다.")
    void givenUsersWithoutProfile_whenToResults_thenSkipProfileLookup() {
        User first = createUser("first", null);
        User second = createUser("second", null);

        List<UserResult> results = assembler.toResults(List.of(first, second));

        assertThat(results).hasSize(2);
        assertThat(results).extracting(UserResult::binaryContentResult).containsOnlyNulls();
        verifyNoInteractions(binaryContents);
    }

    @Test
    @DisplayName("단건 조립 시, 다건 조립과 같은 방식으로 Result를 반환한다.")
    void givenSingleUser_whenToResult_thenReturnResult() {
        BinaryContent profile = createProfile("profile.png");
        User user = createUser("user", profile.getId());
        when(binaryContents.findAllById(List.of(profile.getId()))).thenReturn(List.of(profile));
        when(userSessions.isOnline(user.getId())).thenReturn(true);

        UserResult result = assembler.toResult(user);

        assertThat(result.id()).isEqualTo(user.getId());
        assertThat(result.binaryContentResult().id()).isEqualTo(profile.getId());
        assertThat(result.isOnline()).isTrue();
    }

    private User createUser(String username, UUID profileId) {
        User user = User.createUser(username, username + "@example.com", "password", profileId);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }

    private BinaryContent createProfile(String fileName) {
        BinaryContent profile = BinaryContent.of(fileName, "image/png", new byte[]{1});
        ReflectionTestUtils.setField(profile, "id", UUID.randomUUID());
        return profile;
    }
}
