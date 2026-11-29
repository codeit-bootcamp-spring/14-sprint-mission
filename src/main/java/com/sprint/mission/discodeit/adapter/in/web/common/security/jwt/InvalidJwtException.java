package com.sprint.mission.discodeit.adapter.in.web.common.security.jwt;

import org.springframework.security.core.AuthenticationException;

public final class InvalidJwtException extends AuthenticationException {

    public InvalidJwtException(String message) {
        super(message);
    }

    public InvalidJwtException(String message, Throwable cause) {
        super(message, cause);
    }
}
