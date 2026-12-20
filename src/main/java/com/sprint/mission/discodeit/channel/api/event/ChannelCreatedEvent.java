package com.sprint.mission.discodeit.channel.api.event;

import com.sprint.mission.discodeit.channel.web.dto.ChannelDto;

public record ChannelCreatedEvent(
    ChannelDto channelDto
) {

}
