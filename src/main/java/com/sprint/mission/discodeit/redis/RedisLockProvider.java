package com.sprint.mission.discodeit.redis;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class RedisLockProvider {
    private static final String LOCK_KEY_PREFIX = "discodeit:lock:";
    private static final Duration LOCK_TIMEOUT = Duration.ofSeconds(10);

    private static final RedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then "
            + "return redis.call('del', KEYS[1]) "
            + "else return 0 end", Long.class
    );

    private final StringRedisTemplate stringRedisTemplate;

    @Retryable(includes = RedisLockAcquisitionException.class, maxRetries = 10, delay = 50, multiplier = 2, maxDelay = 500)
    public String acquireLock(String key) {
        String lockToken = UUID.randomUUID().toString();
        Boolean acquired = stringRedisTemplate.opsForValue()
                .setIfAbsent(LOCK_KEY_PREFIX + key, lockToken, LOCK_TIMEOUT);

        if (!Boolean.TRUE.equals(acquired)) {
            throw new RedisLockAcquisitionException(key);
        }
        return lockToken;
    }

    public void releaseLock(String key, String lockToken) {
        stringRedisTemplate.execute(UNLOCK_SCRIPT, List.of(LOCK_KEY_PREFIX + key), lockToken);
    }
}
