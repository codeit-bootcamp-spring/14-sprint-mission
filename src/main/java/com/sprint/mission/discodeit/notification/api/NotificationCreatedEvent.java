package com.sprint.mission.discodeit.notification.api;

import com.sprint.mission.discodeit.notification.web.dto.NotificationDto;

public record NotificationCreatedEvent(
    NotificationDto notificationDto
) {

}
