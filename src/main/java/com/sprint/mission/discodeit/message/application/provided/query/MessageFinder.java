package com.sprint.mission.discodeit.message.application.provided.query;

import com.sprint.mission.discodeit.common.CursorPageResponse;
import com.sprint.mission.discodeit.message.application.dto.MessageCursorRequest;
import com.sprint.mission.discodeit.message.application.dto.MessageDto;
import java.util.UUID;

public interface MessageFinder {

  CursorPageResponse<MessageDto> getByCursor(MessageCursorRequest request);

  MessageDto getById(UUID messageId);
}
