package com.sprint.mission.discodeit.message.application.event;

import java.util.UUID;

public record MessageCreatedEvent(
    UUID messageId,
    UUID channelId,
    UUID authorId,
    String channelName,
    String authorName,
    String content
) {

  public static MessageCreatedEvent to(
      UUID messageId,
      UUID channelId,
      UUID authorId,
      String channelName,
      String authorName,
      String content
  ) {
    return new MessageCreatedEvent(messageId, channelId, authorId, channelName, authorName,
        content);
  }
}
