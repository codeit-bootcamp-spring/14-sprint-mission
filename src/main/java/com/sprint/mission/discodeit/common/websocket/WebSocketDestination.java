package com.sprint.mission.discodeit.common.websocket;

import java.util.UUID;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class WebSocketDestination {

  public static final String ENDPOINT = "/ws";

  public static final String PUBLISH_PREFIX = "/pub";
  public static final String SUBSCRIBE_PREFIX = "/sub";

  public static final String MESSAGES = "/messages";

  public static final String PUBLISH_MESSAGES =
      PUBLISH_PREFIX + MESSAGES;

  private static final String CHANNEL_MESSAGES_TEMPLATE =
      SUBSCRIBE_PREFIX + "/channels.%s.messages";

  public static final String SUBSCRIBE_CHANNEL_MESSAGES =
      CHANNEL_MESSAGES_TEMPLATE.formatted("*");

  public static String channelMessages(UUID channelId) {
    return CHANNEL_MESSAGES_TEMPLATE.formatted(channelId);
  }
}
