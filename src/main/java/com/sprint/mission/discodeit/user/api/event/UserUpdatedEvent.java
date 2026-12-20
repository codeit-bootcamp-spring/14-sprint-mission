package com.sprint.mission.discodeit.user.api.event;

import com.sprint.mission.discodeit.user.web.dto.UserDto;

public record UserUpdatedEvent(
    UserDto userDto
) {

}
