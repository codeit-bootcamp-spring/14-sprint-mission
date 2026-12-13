package com.sprint.mission.discodeit.notification.application;

import com.sprint.mission.discodeit.channel.domain.entity.Channel;
import com.sprint.mission.discodeit.message.domain.entity.Message;
import com.sprint.mission.discodeit.message.domain.repository.MessageRepository;
import com.sprint.mission.discodeit.notification.application.required.NotificationCommandPort;
import com.sprint.mission.discodeit.notification.domain.Notification;
import com.sprint.mission.discodeit.readstatus.domain.entity.ReadStatus;
import com.sprint.mission.discodeit.readstatus.domain.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.user.domain.entity.Role;
import com.sprint.mission.discodeit.user.domain.entity.User;
import com.sprint.mission.discodeit.user.domain.repository.UserRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class NotificationApplicationService implements NotificationUseCase{
  private final NotificationCommandPort notificationCommandPort;

  private final UserRepository userRepository;
  private final MessageRepository messageRepository;
  private final ReadStatusRepository readStatusRepository;

  @Transactional
  @Override
  public void createForMessage(UUID messageId) {
    Message message = messageRepository.getByIdOrThrow(messageId);
    List<ReadStatus> statusList = readStatusRepository.findAllByChannelIdAndEnabledTrue(
        message.getChannel().getId());

    notificationCommandPort.saveAll(toNotifications(message, statusList));
  }

  @Transactional
  @Override
  public void createForUserRole(UUID userId, Role prevRole, Role postRole) {
    String title = "권한이 변경되었습니다.";
    String content = prevRole.name() + " -> " + postRole.name();

    Notification notification = Notification.init(userId, title, content);
    notificationCommandPort.save(notification );
  }

  @Transactional
  @Override
  public void createForBinaryContentUploadFail(String requestId, UUID binaryContentId,
      String errorMessage) {
    List<User> allByRole = userRepository.findAllByRole(Role.ADMIN);
    String title = "S3 업로드가 실패하엿습니다.";
    String content = "Request Id = " + requestId + "\nBinaryContentId = " + binaryContentId + "\nErrorMessage = " + errorMessage;
    List<Notification> notificationList = allByRole.stream()
        .map(user -> Notification.init(user.getId(), title, content))
        .toList();

    notificationCommandPort.saveAll(notificationList);
  }

  private List<Notification> toNotifications(Message message, List<ReadStatus> statusList) {
    UUID senderId = message.getUser().getId();
    String title = message.getUser().getName() + "(#" + message.getChannel().getChannelName() + ")";

    return statusList.stream()
        .filter(readStatus -> !readStatus.getUser().getId().equals(senderId))
        .map(readStatus ->
            Notification.init(readStatus.getUser().getId(), title, message.getContent())
        )
        .toList();
  }
}
