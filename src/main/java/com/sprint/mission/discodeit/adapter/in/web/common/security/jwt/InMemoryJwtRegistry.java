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
        origin.compute(jwtInformation.getUserId(), (userId, queue) -> {
            Queue<JwtInformation> sessions = Objects.isNull(queue)
                    ? new ConcurrentLinkedQueue<>()
                    : queue;

            if (sessions.size() >= maxActiveJwtCount) {
                sessions.poll();
            }
            sessions.add(jwtInformation);
            return sessions;
        });
    }

    @Override
    public void invalidateJwtInformationByUserId(UUID userId) {
        origin.compute(userId, (id, queue) -> {
            if (Objects.isNull(queue)) {
                throw new InvalidJwtException("해당 유저 session registry가 존재하지 않음");
            }
            queue.poll();
            return queue;
        });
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
