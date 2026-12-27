package com.sprint.mission.discodeit.notification.application.provided.query;

import com.sprint.mission.discodeit.notification.application.dto.NotificationDto;
import java.util.List;
import java.util.UUID;

public interface NotificationFinder {

  List<NotificationDto> getAllByReceiverId(UUID receiverId);
}
