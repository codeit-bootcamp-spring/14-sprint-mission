package com.sprint.mission.discodeit.security.jwt;

import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class InMemoryJwtRegistry implements JwtRegistry {

    // <userId, Queue<JwtInformation>>
    private final Map<UUID, Queue<JwtInformation>> origin = new ConcurrentHashMap<>();
    private final int maxActiveJwtCount;
    private final JwtTokenProvider jwtTokenProvider;

    public InMemoryJwtRegistry(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.maxActiveJwtCount = 1;   // 최대 동시 로그인 수
    }

    @Override
    public void registerJwtInformation(JwtInformation jwtInformation) {
        origin.compute(jwtInformation.userId(), (userId, queue) -> {
            if (queue == null) {
                queue = new ConcurrentLinkedQueue<>();
            }
            // 꽉 찼으면 가장 오래된 로그인부터 밀어냄 → 기존 로그인 무효화
            while (queue.size() >= maxActiveJwtCount) {
                queue.poll();
            }
            queue.add(jwtInformation);
            return queue;
        });
    }

    @Override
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

        return rotated.get();
    }

    @Override
    @Scheduled(fixedDelay = 1000 * 60 * 5)
    public void clearExpiredJwtInformation() {
        for (UUID userId : origin.keySet()) {
            origin.computeIfPresent(userId, (key, queue) -> {
                // Refresh Token이 만료됐으면 그 로그인은 완전히 끝난 것
                queue.removeIf(info -> !jwtTokenProvider.validateToken(info.refreshToken()).isValid());
                return queue.isEmpty() ? null : queue;   // null을 반환하면 Map에서 키가 삭제됨
            });
        }
        log.debug("만료된 JWT 정보 정리 완료");
    }
}
