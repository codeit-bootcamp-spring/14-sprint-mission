package com.sprint.mission.discodeit.common.sse;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class SseConstants {

  public static final String ENDPOINT = "/api/sse";

  public static final String LAST_EVENT_ID = "Last-Event-ID";

  public static final String PING = "ping";


}
