package com.sprint.mission.discodeit.common.exception;

public class InvalidTokenException extends DiscodeitException {
    public InvalidTokenException() {
        super(ErrorCode.INVALID_TOKEN);
    }
}
