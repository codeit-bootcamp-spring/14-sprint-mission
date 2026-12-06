package com.sprint.mission.discodeit.auth.security.jwt;

import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class InMemoryJwtRegistry implements JwtRegistry {

    private final Map<UUID, Queue<JwtInformation>> origin = new ConcurrentHashMap<>();
    private final int maxActiveJwtCount;
    private final JwtTokenProvider jwtTokenProvider;

    public InMemoryJwtRegistry(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.maxActiveJwtCount = 1;
    }

    @Override
    @CacheEvict(value = "users", allEntries = true)
    public void registerJwtInformation(JwtInformation jwtInformation) {
        Queue<JwtInformation> queue = origin.computeIfAbsent(
            jwtInformation.userDto().id(), id -> new ConcurrentLinkedQueue<>());
        queue.add(jwtInformation);
        while (queue.size() > maxActiveJwtCount) {
            queue.poll();   // 한도를 넘으면 오래된 것부터 버린다 = 기존 로그인 무효화
        }
    }

    @Override
    @CacheEvict(value = "users", allEntries = true)
    public void invalidateJwtInformationByUserId(UUID userId) {
        origin.remove(userId);
    }

    @Override
    public boolean hasActiveJwtInformationByUserId(UUID userId) {
        Queue<JwtInformation> queue = origin.get(userId);
        return queue != null && !queue.isEmpty();
    }

    @Override
    public boolean hasActiveJwtInformationByAccessToken(String accessToken) {
        return origin.values().stream().flatMap(Queue::stream)
            .anyMatch(info -> info.accessToken().equals(accessToken));
    }

    @Override
    public boolean hasActiveJwtInformationByRefreshToken(String refreshToken) {
        return origin.values().stream().flatMap(Queue::stream)
            .anyMatch(info -> info.refreshToken().equals(refreshToken));
    }

    @Override
    public void rotateJwtInformation(String refreshToken, JwtInformation newJwtInformation) {
        Queue<JwtInformation> queue = origin.get(newJwtInformation.userDto().id());
        if (queue == null) {
            return;
        }
        queue.removeIf(info -> info.refreshToken().equals(refreshToken));  // 헌 줄 지우고
        queue.add(newJwtInformation);
    }

    @Override
    @Scheduled(fixedDelay = 1000 * 60 * 5)
    @CacheEvict(value = "users", allEntries = true)
    public void clearExpiredJwtInformation() {
        origin.values().forEach(queue ->
            queue.removeIf(info -> !jwtTokenProvider.validate(info.refreshToken())));
        origin.values().removeIf(Queue::isEmpty);
    }
}
