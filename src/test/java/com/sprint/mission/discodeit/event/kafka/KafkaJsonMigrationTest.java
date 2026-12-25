package com.sprint.mission.discodeit.event.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.entity.Role;
import com.sprint.mission.discodeit.event.message.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class KafkaJsonMigrationTest {
  private final JsonMapper mapper = JsonMapper.builder().build();

  @Test
  void roleEventRoundTrips() {
    var event = new RoleUpdatedEvent(UUID.randomUUID(), Role.USER, Role.ADMIN, Instant.now());
    var result = mapper.readValue(mapper.writeValueAsString(event), RoleUpdatedEvent.class);
    assertThat(result).usingRecursiveComparison().isEqualTo(event);
  }

  @Test
  void messageEventRoundTrips() {
    var now = Instant.now();
    var event = new MessageCreatedEvent(
        new MessageDto(UUID.randomUUID(), now, now, "message", UUID.randomUUID(), null, List.of()), now);
    var result = mapper.readValue(mapper.writeValueAsString(event), MessageCreatedEvent.class);
    assertThat(result).usingRecursiveComparison().isEqualTo(event);
  }
}
