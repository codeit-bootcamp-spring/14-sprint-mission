package com.sprint.mission.discodeit.readstatus.application.dto;

import java.time.Instant;

public record ReadStatusUpdateRequest(
    Instant newLastReadAt,
    Boolean notificationCheck
) {

  public static ReadStatusUpdateRequest to(
      Instant newLastReadAt,
      Boolean notificationCheck
  ) {
    return new ReadStatusUpdateRequest(newLastReadAt, notificationCheck);
  }
}
