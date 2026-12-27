package com.sprint.mission.discodeit.security.jwt;

import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class InMemoryJwtRegistry implements JwtRegistry {

    // <userId, Queue<JwtInformation>>
    private final Map<UUID, Queue<JwtInformation>> origin = new ConcurrentHashMap<>();
    private final int maxActiveJwtCount;
    private final JwtTokenProvider jwtTokenProvider;
    private final CacheManager cacheManager;

    public InMemoryJwtRegistry(JwtTokenProvider jwtTokenProvider, CacheManager cacheManager) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.cacheManager = cacheManager;
        this.maxActiveJwtCount = 1;   // 최대 동시 로그인 수
    }

    @Override
    public void registerJwtInformation(JwtInformation jwtInformation) {
        origin.compute(jwtInformation.userId(), (userId, queue) -> {
            if (queue == null) {
                queue = new ConcurrentLinkedQueue<>();
            }
            while (queue.size() >= maxActiveJwtCount) {
                queue.poll();
            }
            queue.add(jwtInformation);
            return queue;
        });
        evictOnlineDependentCaches();
    }

    @Override
    public void invalidateJwtInformationByUserId(UUID userId) {
        origin.remove(userId);
        evictOnlineDependentCaches();
    }

    @Override
    public boolean hasActiveJwtInformationByUserId(UUID userId) {
        Queue<JwtInformation> queue = origin.get(userId);
        return queue != null && !queue.isEmpty();
    }

    @Override
    public boolean hasActiveJwtInformationByAccessToken(String accessToken) {
        return origin.values().stream()
            .flatMap(Queue::stream)
            .anyMatch(info -> info.accessToken().equals(accessToken));
    }

    @Override
    public boolean hasActiveJwtInformationByRefreshToken(String refreshToken) {
        return origin.values().stream()
            .flatMap(Queue::stream)
            .anyMatch(info -> info.refreshToken().equals(refreshToken));
    }

    @Override
    public boolean rotateJwtInformation(String refreshToken, JwtInformation newJwtInformation) {
        AtomicBoolean rotated = new AtomicBoolean(false);

        origin.computeIfPresent(newJwtInformation.userId(), (userId, queue) -> {
            boolean removed = queue.removeIf(info -> info.refreshToken().equals(refreshToken));
            if (removed) {
                queue.add(newJwtInformation);
                rotated.set(true);
            }
            return queue;
        });

        return rotated.get();   // 로그인 상태는 그대로라 캐시 무효화 불필요
    }

    @Override
    @Scheduled(fixedDelay = 1000 * 60 * 5)
    public void clearExpiredJwtInformation() {
        AtomicBoolean removedAny = new AtomicBoolean(false);

        for (UUID userId : origin.keySet()) {
            origin.computeIfPresent(userId, (key, queue) -> {
                boolean removed = queue.removeIf(
                    info -> !jwtTokenProvider.validateToken(info.refreshToken()).isValid());
                if (removed) {
                    removedAny.set(true);
                }
                return queue.isEmpty() ? null : queue;
            });
        }

        // 실제로 지운 게 있을 때만 캐시 무효화
        if (removedAny.get()) {
            evictOnlineDependentCaches();
        }
        log.debug("만료된 JWT 정보 정리 완료: removed={}", removedAny.get());
    }

    // online 값을 담고 있는 캐시들(사용자 목록, 채널 참여자) 무효화
    private void evictOnlineDependentCaches() {
        clearCache("users");
        clearCache("userChannels");
    }

    private void clearCache(String name) {
        Cache cache = cacheManager.getCache(name);
        if (cache != null) {
            cache.clear();
        }
    }
}