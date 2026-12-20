package com.sprint.mission.discodeit.binarycontent.api.event;

import com.sprint.mission.discodeit.binarycontent.web.dto.BinaryContentDto;

public record BinaryContentUpdatedEvent(
    BinaryContentDto binaryContentDto
) {

}
