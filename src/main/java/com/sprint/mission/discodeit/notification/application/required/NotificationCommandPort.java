package com.sprint.mission.discodeit.notification.application.required;

import com.sprint.mission.discodeit.notification.domain.Notification;
import java.util.List;
public interface NotificationCommandPort {
    Notification save(Notification notification);
    List<Notification> saveAll(List<Notification> notifications);
}
