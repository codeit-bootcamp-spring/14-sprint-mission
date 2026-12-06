package com.sprint.mission.discodeit.notification.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.sprint.mission.discodeit.channel.domain.Channel;
import com.sprint.mission.discodeit.channel.domain.ChannelType;
import com.sprint.mission.discodeit.notification.domain.Notification;
import com.sprint.mission.discodeit.notification.event.MessageCreatedEvent;
import com.sprint.mission.discodeit.notification.event.NotificationRequiredEventListener;
import com.sprint.mission.discodeit.notification.event.RoleUpdatedEvent;
import com.sprint.mission.discodeit.notification.event.S3UploadFailedEvent;
import com.sprint.mission.discodeit.notification.repository.NotificationRepository;
import com.sprint.mission.discodeit.readStatus.domain.ReadStatus;
import com.sprint.mission.discodeit.readStatus.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.user.domain.Role;
import com.sprint.mission.discodeit.user.domain.User;
import com.sprint.mission.discodeit.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class NotificationRequiredEventListenerTest {

    @Mock
    private ReadStatusRepository readStatusRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private NotificationRequiredEventListener listener;

    @Captor
    private ArgumentCaptor<List<Notification>> notificationsCaptor;

    private ReadStatus readStatusOf(UUID userId, Channel channel) {
        User user = User.create("user-" + userId, userId + "@test.com", "password1234");
        ReflectionTestUtils.setField(user, "id", userId);
        return new ReadStatus(user, channel);
    }

    @Test
    @DisplayName("메시지 등록 - 알림을 켠 사용자들에게 '보낸 사람 (#채널명)' 제목으로 알림을 만들고, 보낸 사람은 제외한다")
    void onMessageCreated() {
        UUID channelId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();
        UUID leeId = UUID.randomUUID();
        UUID parkId = UUID.randomUUID();
        Channel channel = new Channel(ChannelType.PRIVATE, null, null);
        given(readStatusRepository.findAllByChannelIdAndNotificationEnabledTrue(channelId))
            .willReturn(
                List.of(readStatusOf(authorId, channel), readStatusOf(leeId, channel), readStatusOf(parkId, channel)));

        listener.on(new MessageCreatedEvent(channelId, "공지", authorId, "kim", "안녕하세요"));

        then(notificationRepository).should().saveAll(notificationsCaptor.capture());
        List<Notification> saved = notificationsCaptor.getValue();
        assertThat(saved).extracting(Notification::getReceiverId).containsExactlyInAnyOrder(leeId, parkId);
        assertThat(saved).allSatisfy(notification -> {
            assertThat(notification.getTitle()).isEqualTo("kim (#공지)");
            assertThat(notification.getContent()).isEqualTo("안녕하세요");
        });
    }

    @Test
    @DisplayName("메시지 등록 - 알림을 켠 사용자가 보낸 사람뿐이면 알림을 만들지 않는다")
    void onMessageCreated_onlyAuthor() {
        UUID channelId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();
        Channel channel = new Channel(ChannelType.PRIVATE, null, null);
        given(readStatusRepository.findAllByChannelIdAndNotificationEnabledTrue(channelId))
            .willReturn(List.of(readStatusOf(authorId, channel)));

        listener.on(new MessageCreatedEvent(channelId, "공지", authorId, "kim", "안녕하세요"));

        then(notificationRepository).should().saveAll(notificationsCaptor.capture());
        assertThat(notificationsCaptor.getValue()).isEmpty();
    }

    @Test
    @DisplayName("권한 변경 - 당사자에게 '권한이 변경되었습니다.' / 'USER -> CHANNEL_MANAGER' 알림을 만든다")
    void onRoleUpdated() {
        UUID userId = UUID.randomUUID();

        listener.on(new RoleUpdatedEvent(userId, Role.USER, Role.CHANNEL_MANAGER));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        then(notificationRepository).should().save(captor.capture());
        assertThat(captor.getValue().getReceiverId()).isEqualTo(userId);
        assertThat(captor.getValue().getTitle()).isEqualTo("권한이 변경되었습니다.");
        assertThat(captor.getValue().getContent()).isEqualTo("USER -> CHANNEL_MANAGER");
    }

    @Test
    @DisplayName("S3 업로드 실패 - 관리자 전원에게 작업 이름을 제목으로, Request ID/BinaryContentId/실패 이유를 내용으로 알림을 만든다")
    void onS3UploadFailed() {
        UUID binaryContentId = UUID.randomUUID();
        User admin1 = User.create("admin-one", "admin1@test.com", "password1234");
        User admin2 = User.create("admin-two", "admin2@test.com", "password1234");
        UUID admin1Id = UUID.randomUUID();
        UUID admin2Id = UUID.randomUUID();
        ReflectionTestUtils.setField(admin1, "id", admin1Id);
        ReflectionTestUtils.setField(admin2, "id", admin2Id);
        given(userRepository.findAllByRole(Role.ADMIN)).willReturn(List.of(admin1, admin2));

        listener.on(new S3UploadFailedEvent(binaryContentId, "req-1234", "S3 연결 실패"));

        then(notificationRepository).should().saveAll(notificationsCaptor.capture());
        List<Notification> saved = notificationsCaptor.getValue();
        assertThat(saved).extracting(Notification::getReceiverId).containsExactlyInAnyOrder(admin1Id, admin2Id);
        assertThat(saved).allSatisfy(notification -> {
            assertThat(notification.getTitle()).isEqualTo("S3 파일 업로드 실패");
            assertThat(notification.getContent()).isEqualTo(
                "RequestId: req-1234\nBinaryContentId: " + binaryContentId + "\nError: S3 연결 실패");
        });
    }

    @Test
    @DisplayName("S3 업로드 실패 - 관리자가 한 명도 없으면 알림을 만들지 않는다")
    void onS3UploadFailed_noAdmin() {
        given(userRepository.findAllByRole(Role.ADMIN)).willReturn(List.of());

        listener.on(new S3UploadFailedEvent(UUID.randomUUID(), "req-1234", "S3 연결 실패"));

        then(notificationRepository).should().saveAll(notificationsCaptor.capture());
        assertThat(notificationsCaptor.getValue()).isEmpty();
    }
}
