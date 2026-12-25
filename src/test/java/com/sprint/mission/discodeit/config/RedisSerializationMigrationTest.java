package com.sprint.mission.discodeit.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sprint.mission.discodeit.dto.data.*;
import com.sprint.mission.discodeit.entity.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import tools.jackson.databind.json.JsonMapper;

class RedisSerializationMigrationTest {
  @SuppressWarnings("unchecked")
  private final SerializationPair<Object> pair = (SerializationPair<Object>) (Object)
      new CacheConfig().redisCacheConfiguration(JsonMapper.builder().build())
          .getValueSerializationPair();

  @Test
  void cacheDtosPreserveTypeUuidTimeAndEnum() {
    var user = new UserDto(UUID.randomUUID(), "user", "user@example.test", null, true, Role.USER);
    var channel = new ChannelDto(UUID.randomUUID(), ChannelType.PUBLIC, "channel", "description",
        List.of(user), Instant.parse("2026-01-01T00:00:00Z"));
    assertThat(pair.read(pair.write(List.of(channel)))).isEqualTo(List.of(channel));
    var notification = new NotificationDto(UUID.randomUUID(), Instant.now(), user.id(), "title", "body");
    assertThat(pair.read(pair.write(List.of(notification)))).isEqualTo(List.of(notification));
    assertThat(pair.read(pair.write(List.of(user)))).isEqualTo(List.of(user));
  }

  @Test
  void emptyCollectionsRoundTrip() {
    assertThat(pair.read(pair.write(List.of()))).isEqualTo(List.of());
  }

  @Test
  void unrelatedTypesAreRejected() {
    byte[] payload = "{\"@class\":\"java.io.File\",\"path\":\"/tmp/ignored\"}"
        .getBytes(java.nio.charset.StandardCharsets.UTF_8);
    assertThatThrownBy(() -> pair.read(java.nio.ByteBuffer.wrap(payload)))
        .isInstanceOf(org.springframework.data.redis.serializer.SerializationException.class);
  }
}
