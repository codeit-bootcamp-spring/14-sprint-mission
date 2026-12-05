package com.sprint.mission.discodeit.common.exception;

public class NotificationNotFoundException extends DiscodeitException {
    public NotificationNotFoundException() {
        super(ErrorCode.NOTIFICATION_NOT_FOUND);
    }
}
