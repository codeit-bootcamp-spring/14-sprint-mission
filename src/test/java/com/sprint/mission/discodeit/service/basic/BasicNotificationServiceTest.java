package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.data.NotificationDto;
import com.sprint.mission.discodeit.entity.Notification;
import com.sprint.mission.discodeit.exception.notification.NotificationForbiddenException;
import com.sprint.mission.discodeit.exception.notification.NotificationNotFoundException;
import com.sprint.mission.discodeit.mapper.NotificationMapper;
import com.sprint.mission.discodeit.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.security.core.parameters.P;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class BasicNotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationMapper notificationMapper;

    @Mock
    private CacheManager cacheManager;

    @InjectMocks
    private BasicNotificationService notificationService;

    private UUID notificationId;
    private UUID receiverId;
    private Notification notification;

    @BeforeEach
    void setUp() {
        notificationId = UUID.randomUUID();
        receiverId = UUID.randomUUID();
        notification = new Notification(receiverId, "alice (#general)", "안녕");
        ReflectionTestUtils.setField(notification, "id", notificationId);
    }

    @Test
    @DisplayName("내 알림 목록 조회 성공")
    void findAllByReceiverId_Success() {
        // given
        NotificationDto dto = new NotificationDto(notificationId, Instant.now(), receiverId, "alice (#general)", "안녕");
        given(notificationRepository.findAllByReceiverIdOrderByCreatedAtDesc(receiverId))
                .willReturn(List.of(notification));
        given(notificationMapper.toDto(notification)).willReturn(dto);

        // when
        List<NotificationDto> result = notificationService.findAllByReceiverId(receiverId);

        // then
        assertThat(result).containsExactly(dto);
    }

    @Test
    @DisplayName("본인 알림 삭제 성공")
    void delete_Success() {
        // given

        given(notificationRepository.findById(notificationId)).willReturn(Optional.of(notification));

        // when
        notificationService.delete(notificationId, receiverId);

        // then
        verify(notificationRepository).delete(notification);
    }

    @Test
    @DisplayName("존재하지 않은 알림 삭제 시 NotificationNotFoundException (404)")
    void delete_NotFound() {
        // given
        given(notificationRepository.findById(notificationId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> notificationService.delete(notificationId, receiverId))
                .isInstanceOf(NotificationNotFoundException.class);
    }

    @Test
    @DisplayName("다른 사람의 알림 삭제 시 NotificationForbiddenException (403)")
    void delete_Forbidden() {
        //given
        UUID otherUserId = UUID.randomUUID();

        given(notificationRepository.findById(notificationId)).willReturn(Optional.of(notification));

        // when & then
        assertThatThrownBy(() -> notificationService.delete(notificationId, otherUserId))
                .isInstanceOf(NotificationForbiddenException.class);
        verify(notificationRepository, never()).delete(any());
    }

    @Test
    @DisplayName("알림 생성 시 저장 후 수신자별 알림 캐시를 비운다")
    void create_SavesAndEvictsCache() {
        // given
        UUID receiver2 = UUID.randomUUID();
        Cache cache = org.mockito.Mockito.mock(Cache.class);
        given(cacheManager.getCache("notifications")).willReturn(cache);

        // when
        notificationService.create(List.of(receiverId, receiver2), "제목", "내용");

        // then
        verify(notificationRepository).saveAll(anyList());
        verify(cache).evict(receiverId);
        verify(cache).evict(receiver2);
    }

    @Test
    @DisplayName("수신자가 없으면 아무것도 저장하지 않는다")
    void create_EmptyReceivers() {
        // when
        notificationService.create(List.of(), "제목", "내용");

        // then
        verify(notificationRepository, never()).saveAll(anyList());
    }
}
