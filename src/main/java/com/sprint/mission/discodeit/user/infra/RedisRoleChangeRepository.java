package com.sprint.mission.discodeit.user.infra;

import com.sprint.mission.discodeit.global.security.JwtProperties;
import com.sprint.mission.discodeit.user.domain.repository.RoleChangeRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

@RequiredArgsConstructor
@Repository
public class RedisRoleChangeRepository implements RoleChangeRepository {
  private static final String KEY_PREFIX = "role-changed:";
  private final StringRedisTemplate redisTemplate;
  private final JwtProperties jwtProperties;

  @Override
  public void markChanged(UUID userId, Instant changeAt) {
    redisTemplate.opsForValue().set(
        KEY_PREFIX + userId,
        changeAt.toString(),
        Duration.ofMillis(jwtProperties.accessTokenExpireTime())
    );
  }

  @Override
  public Optional<Instant> findChangeAt(UUID userId) {
    String value = redisTemplate.opsForValue().get(KEY_PREFIX + userId);
    return Optional.ofNullable(value).map(Instant::parse);
  }
}
