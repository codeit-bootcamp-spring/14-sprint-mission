package com.sprint.mission.discodeit.notification.event.kafka;

import java.util.List;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.sprint.mission.discodeit.notification.domain.Notification;
import com.sprint.mission.discodeit.notification.event.MessageCreatedEvent;
import com.sprint.mission.discodeit.notification.event.RoleUpdatedEvent;
import com.sprint.mission.discodeit.notification.event.S3UploadFailedEvent;
import com.sprint.mission.discodeit.notification.repository.NotificationRepository;
import com.sprint.mission.discodeit.readStatus.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.user.domain.Role;
import com.sprint.mission.discodeit.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationRequiredTopicListener {
    private final ReadStatusRepository readStatusRepository;
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    @CacheEvict(value = "notifications", allEntries = true)
    @KafkaListener(topics = "discodeit.MessageCreatedEvent")
    public void onMessageCreatedEvent(String kafkaEvent) {
        MessageCreatedEvent event = objectMapper.readValue(kafkaEvent, MessageCreatedEvent.class);

        String title = event.authorName() + " (#" + event.channelName() + ")";

        List<Notification> notifications = readStatusRepository
            .findAllByChannelIdAndNotificationEnabledTrue(event.channelId()).stream()
            .map(readStatus -> readStatus.getUser().getId())
            .filter(userId -> !userId.equals(event.authorId()))        // 보낸 사람은 제외
            .map(userId -> new Notification(userId, title, event.content()))
            .toList();

        notificationRepository.saveAll(notifications);
    }

    @Transactional
    @CacheEvict(value = "notifications", allEntries = true)
    @KafkaListener(topics = "discodeit.RoleUpdatedEvent")
    public void onRoleUpdatedEvent(String kafkaEvent) {
        RoleUpdatedEvent event = objectMapper.readValue(kafkaEvent, RoleUpdatedEvent.class);

        notificationRepository.save(new Notification(
            event.userId(), "권한이 변경되었습니다.", event.oldRole() + " -> " + event.newRole()));
    }

    @Transactional
    @CacheEvict(value = "notifications", allEntries = true)
    @KafkaListener(topics = "discodeit.S3UploadFailedEvent")
    public void onS3UploadFailedEvent(String kafkaEvent) {
        S3UploadFailedEvent event = objectMapper.readValue(kafkaEvent, S3UploadFailedEvent.class);

        String content = "RequestId: " + event.requestId() + "\n"
            + "BinaryContentId: " + event.binaryContentId() + "\n"
            + "Error: " + event.errorMessage();

        List<Notification> notifications = userRepository.findAllByRole(Role.ADMIN).stream()
            .map(admin -> new Notification(admin.getId(), "S3 파일 업로드 실패", content))
            .toList();

        notificationRepository.saveAll(notifications);
    }
}
