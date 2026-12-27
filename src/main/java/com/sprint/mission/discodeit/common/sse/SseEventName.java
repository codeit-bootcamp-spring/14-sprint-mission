package com.sprint.mission.discodeit.common.sse;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SseEventName {

  NOTIFICATION_CREATED("notifications.created"),

  BINARY_CONTENT_UPDATED("binaryContents.updated"),

  CHANNEL_CREATED("channels.created"),
  CHANNEL_UPDATED("channels.updated"),
  CHANNEL_DELETED("channels.deleted"),

  USER_CREATED("users.created"),
  USER_UPDATED("users.updated"),
  USER_DELETED("users.deleted");

  private final String value;
}
