package com.sprint.mission.discodeit.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.sprint.mission.discodeit.dto.data.JwtInformation;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.entity.Role;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.serializer.RedisSerializer;
import tools.jackson.databind.json.JsonMapper;

class RedisConfigTest {

    private final RedisSerializer<Object> serializer =
            new RedisConfig().redisSerializer(JsonMapper.builder().build());

    @Test
    @DisplayName("JwtInformation은 Redis 직렬화 후 그대로 복원된다")
    void jwtInformationRoundTrip() {
        UserDto user = new UserDto(UUID.randomUUID(), "user", "user@test.com", null, true, Role.USER);
        JwtInformation jwtInformation = new JwtInformation(user, "access-token", "refresh-token");

        Object restored = serializer.deserialize(serializer.serialize(jwtInformation));

        assertThat(restored).isEqualTo(jwtInformation);
    }
}