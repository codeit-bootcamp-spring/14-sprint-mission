package com.sprint.mission.discodeit.event.message;

import com.sprint.mission.discodeit.dto.data.UserDto;

import java.time.Instant;

public class UserUpdateEvent extends UpdatedEvent<UserDto> {
    public UserUpdateEvent(UserDto from, UserDto to, Instant updatedAt) {
        super(from, to, updatedAt);
    }
}
