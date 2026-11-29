package com.sprint.mission.discodeit.adapter.in.web.common.security.jwt;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

@Component
@RequiredArgsConstructor
public class InMemoryJwtRegistry implements JwtRegistry {

    private final JwtTokenProvider jwtTokenProvider;

    private final int maxActiveJwtCount = 1;
    private final Map<UUID, Queue<JwtInformation>> origin = new ConcurrentHashMap<>(maxActiveJwtCount);

    @Override
    public void registerJwtInformation(JwtInformation jwtInformation) {
        UUID userId  = jwtInformation.getUserId();
        if (!origin.containsKey(userId)) {
            origin.put(userId, new ConcurrentLinkedQueue<>());
        }

        Queue<JwtInformation> queue = origin.get(userId);
        if (queue.size() >=  maxActiveJwtCount) {
            queue.poll();
        }
        queue.add(jwtInformation);
    }

    @Override
    public void invalidateJwtInformationByUserId(UUID userId) {
        if (!origin.containsKey(userId)) {
            throw new InvalidJwtException("해당 유저 session registry가 존재하지 않음");
        }
        Queue<JwtInformation> queue = origin.get(userId);
        queue.poll();
    }

    @Override
    public boolean hasActiveJwtInformationByUserId(UUID userId) {
        if (!origin.containsKey(userId)) {
            return false;
        }

        Queue<JwtInformation> queue = origin.get(userId);
        return queue.size() == maxActiveJwtCount;
    }

    @Override
    public boolean hasActiveJwtInformationByAccessToken(String accessToken) {
        return origin.values().stream()
                .map(Queue::peek)
                .filter(Objects::nonNull)
                .anyMatch(info -> info.accessToken().equals(accessToken));
    }

    @Override
    public boolean hasActiveJwtInformationByRefreshToken(String refreshToken) {
        return origin.values().stream()
                .map(Queue::peek)
                .filter(Objects::nonNull)
                .anyMatch(info -> info.refreshToken().equals(refreshToken));
    }

    @Override
    public void rotateJwtInformation(String refreshToken, JwtInformation newJwtInformation) {
        origin.compute(newJwtInformation.getUserId(), (userId, queue) -> {
            JwtInformation current = queue == null ? null : queue.peek();
            if (current == null) {
                throw new InvalidJwtException("rotate할 refresh token 없음");
            }
            if (!current.refreshToken().equals(refreshToken)) {
                throw new InvalidJwtException("활성 상태가 아닌 리프레시 토큰");
            }

            Queue<JwtInformation> rotatedQueue = new ConcurrentLinkedQueue<>();
            rotatedQueue.add(newJwtInformation);
            return rotatedQueue;
        });
    }

    @Scheduled(fixedDelay = 1000 * 60 * 5)
    @Override
    public void clearExpiredJwtInformation() {
        for (UUID userId : origin.keySet()) {
            origin.computeIfPresent(userId, (id, queue) -> {
                queue.removeIf(info -> jwtTokenProvider.isExpired(info.refreshToken()));
                return queue;
            });
        }
    }
}
