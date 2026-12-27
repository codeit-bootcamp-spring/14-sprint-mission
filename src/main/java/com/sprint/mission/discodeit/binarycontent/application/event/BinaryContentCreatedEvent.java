package com.sprint.mission.discodeit.binarycontent.application.event;

import java.util.UUID;

public record BinaryContentCreatedEvent(
    UUID binaryContentId,
    byte[] bytes
) {

  public static BinaryContentCreatedEvent to(UUID binaryContentId, byte[] bytes) {
    return new BinaryContentCreatedEvent(binaryContentId, bytes);
  }
}
