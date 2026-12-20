package com.sprint.mission.discodeit.adapter.in.web.common.sse;

public final class SseConnectionException extends RuntimeException {

    public SseConnectionException(String message) {
        super(message);
    }

    public SseConnectionException(String message, Throwable cause) {
        super(message, cause);
    }
}
