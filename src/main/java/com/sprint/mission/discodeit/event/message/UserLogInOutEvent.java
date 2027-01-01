package com.sprint.mission.discodeit.event.message;

import lombok.Getter;

import java.util.UUID;

@Getter
public class UserLogInOutEvent {
    private final UUID userId;
    private final boolean loggedIn;

    public UserLogInOutEvent(UUID userId, boolean loggedIn) {
        this.userId = userId;
        this.loggedIn = loggedIn;
    }
}
