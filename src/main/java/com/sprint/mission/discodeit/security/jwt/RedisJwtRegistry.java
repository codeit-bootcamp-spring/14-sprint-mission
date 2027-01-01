package com.sprint.mission.discodeit.security.jwt;

import com.sprint.mission.discodeit.dto.data.JwtInformation;
import com.sprint.mission.discodeit.redis.RedisLockProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
public class RedisJwtRegistry implements JwtRegistry {
    private static final String USER_KEY_PREFIX = "discodeit:jwt:user:";
    private static final String ACCESS_KEY_PREFIX = "discodeit:jwt:access:";
    private static final String REFRESH_KEY_PREFIX = "discodeit:jwt:refresh:";
    private static final String LOCK_KEY_PREFIX = "jwt:user:";

    private final int maxActiveJwtCount;
    private final Duration accessTokenTtl;
    private final Duration refreshTokenTtl;
    private final JwtTokenProvider jwtTokenProvider;
    private final RedisTemplate<String, Object> redisTemplate;
    private final RedisLockProvider redisLockProvider;

    @CacheEvict(value = "users", key = "'all'")
    @Override
    public void registerJwtInformation(JwtInformation jwtInformation) {
        UUID userId = jwtInformation.getUserDto().id();
        String userKey = userKey(userId);

        withUserLock(userId, () -> {
            Long size = redisTemplate.opsForList().size(userKey);
            while (size != null && size >= maxActiveJwtCount) {
                Object oldest = redisTemplate.opsForList().leftPop(userKey);
                if (oldest instanceof JwtInformation deprecated) {
                    removeTokenIndex(deprecated.getAccessToken(), deprecated.getRefreshToken());
                }
                size = redisTemplate.opsForList().size(userKey);
            }

            redisTemplate.opsForList().rightPush(userKey, jwtInformation);
            redisTemplate.expire(userKey, refreshTokenTtl);
            addTokenIndex(userId, jwtInformation.getAccessToken(), jwtInformation.getRefreshToken());
        });
    }

    @CacheEvict(value = "users", key = "'all'")
    @Override
    public void invalidateJwtInformationByUserId(UUID userId) {
        String userKey = userKey(userId);

        withUserLock(userId, () -> {
            List<Object> jwtInformations = redisTemplate.opsForList().range(userKey, 0, -1);
            if (jwtInformations != null) {
                jwtInformations.forEach(value -> {
                    if (value instanceof JwtInformation jwtInformation) {
                        removeTokenIndex(jwtInformation.getAccessToken(), jwtInformation.getRefreshToken());
                    }
                });
            }
            redisTemplate.delete(userKey);
        });
    }

    @Override
    public boolean hasActiveJwtInformationByUserId(UUID userId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(userKey(userId)));
    }

    @Override
    public boolean hasActiveJwtInformationByAccessToken(String accessToken) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(ACCESS_KEY_PREFIX + accessToken));
    }

    @Override
    public boolean hasActiveJwtInformationByRefreshToken(String refreshToken) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(REFRESH_KEY_PREFIX + refreshToken));
    }

    @Override
    public void rotateJwtInformation(String refreshToken, JwtInformation newJwtInformation) {
        UUID userId = newJwtInformation.getUserDto().id();
        String userKey = userKey(userId);

        withUserLock(userId, () -> {
            List<Object> jwtInformations = redisTemplate.opsForList().range(userKey, 0, -1);
            if (jwtInformations == null) {
                return;
            }

            for (int i = 0; i < jwtInformations.size(); i++) {
                if (jwtInformations.get(i) instanceof JwtInformation jwtInformation
                        && jwtInformation.getRefreshToken().equals(refreshToken)) {
                    removeTokenIndex(jwtInformation.getAccessToken(), jwtInformation.getRefreshToken());
                    jwtInformation.rotate(
                            newJwtInformation.getAccessToken(), newJwtInformation.getRefreshToken());
                    redisTemplate.opsForList().set(userKey, i, jwtInformation);
                    redisTemplate.expire(userKey, refreshTokenTtl);
                    addTokenIndex(userId, jwtInformation.getAccessToken(), jwtInformation.getRefreshToken());
                            return;

                }
            }
        });
    }

    @Scheduled(fixedDelay = 1000 * 60 * 5)
    @Override
    public void clearExpiredJwtInformation() {
        ScanOptions options = ScanOptions.scanOptions()
                .match(USER_KEY_PREFIX + "*")
                .count(100)
                .build();

        try (Cursor<String> cursor = redisTemplate.scan(options)){
            cursor.forEachRemaining(userKey -> {
                UUID userId = UUID.fromString(userKey.substring(USER_KEY_PREFIX.length()));
                withUserLock(userId, () -> removeExpiredJwtInformations(userKey));
            });
        }
    }

    private void removeExpiredJwtInformations(String userkey) {
        List<Object> jwtInformations = redisTemplate.opsForList().range(userkey, 0 , -1);
        if (jwtInformations == null || jwtInformations.isEmpty()) {
            return;
        }

        List<Object> validJwtInformations = new ArrayList<>();
        for (Object value : jwtInformations) {
            if (value instanceof JwtInformation jwtInformation) {
                boolean isValid = jwtTokenProvider.validateAccessToken(jwtInformation.getAccessToken())
                && jwtTokenProvider.validateRefreshToken(jwtInformation.getRefreshToken());
                if (isValid) {
                    validJwtInformations.add(jwtInformation);
                } else {
                    removeTokenIndex(jwtInformation.getAccessToken(), jwtInformation.getRefreshToken());
                }
            }
        }

        if (validJwtInformations.size() == jwtInformations.size()) {
            return;
        }

        redisTemplate.delete(userkey);
        if (!validJwtInformations.isEmpty()) {
            redisTemplate.opsForList().rightPushAll(userkey, validJwtInformations);
            redisTemplate.expire(userkey, refreshTokenTtl);
        }
    }

    private void withUserLock(UUID userId, Runnable task) {
        String lockKey = LOCK_KEY_PREFIX + userId;
        String lockToken = redisLockProvider.acquireLock(lockKey);
        try {
            task.run();
        } finally {
            redisLockProvider.releaseLock(lockKey, lockToken);
        }
    }

    private void addTokenIndex(UUID userId, String accessToken, String refreshToken) {
        redisTemplate.opsForValue().set(ACCESS_KEY_PREFIX + accessToken, userId.toString(), accessTokenTtl);
        redisTemplate.opsForValue().set(REFRESH_KEY_PREFIX + refreshToken, userId.toString(), refreshTokenTtl);
    }

    private void removeTokenIndex(String accessToken, String refreshToken) {
        redisTemplate.delete(List.of(ACCESS_KEY_PREFIX + accessToken, REFRESH_KEY_PREFIX + refreshToken));
    }

    private String userKey(UUID userId) {
        return USER_KEY_PREFIX + userId;
    }
}
