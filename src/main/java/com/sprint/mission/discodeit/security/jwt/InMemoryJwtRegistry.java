package com.sprint.mission.discodeit.security.jwt;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * 메모리(Map)에 로그인 정보를 저장하는 JwtRegistry. 구현체입니다.
 * 서버를 재시작하면 모든 로그인 정보가 사라집니다. (세션과 동일)
 */
@Slf4j
@Component
public class InMemoryJwtRegistry implements JwtRegistry {

    // <userId, Queue<JwtInformation>>
    private final Map<UUID, Queue<JwtInformation>> origin = new ConcurrentHashMap<>();
    private final int maxActiveJwtCount;
    private final JwtTokenProvider jwtTokenProvider;

    public InMemoryJwtRegistry(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.maxActiveJwtCount = 1; // 동시 로그인 1개만 허용
    }

    @Override
    public void registerJwtInformation(JwtInformation jwtInformation) {
        UUID userId = jwtInformation.getUserDto().id();
        origin.compute(userId, (key, queue) -> {
            if (queue == null) {
                queue = new ConcurrentLinkedDeque<>();
            }
            // 최대 개수를 넘으면 가장 오래된 로그인부터 제거 -> 기존 로그인 무효화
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
                .anyMatch(info -> info.getAccessToken().equals(accessToken));
    }

    @Override
    public boolean hasActiveJwtInformationByRefreshToken(String refreshToken) {
        return origin.values().stream()
                .flatMap(Queue::stream)
                .anyMatch(info -> info.getRefreshToken().equals(refreshToken));
    }

    @Override
    public void rotateJwtInformation(String refreshToken, JwtInformation newJwtInformation) {
        origin.values().stream()
                .flatMap(Queue::stream)
                .filter(info -> info.getRefreshToken().equals(refreshToken))
                .findFirst()
                .ifPresent(info -> info.rotate(
                        newJwtInformation.getAccessToken(),
                        newJwtInformation.getRefreshToken()
                ));
    }

    // 5분마다 리프레시 토큰까지 만료된 로그인 정보를 정리합니다.
    @Scheduled(fixedDelay = 1000 * 60 * 5)
    @Override
    public void clearExpiredJwtInformation() {
        origin.forEach((userId, queue) -> {
            queue.removeIf(info -> !jwtTokenProvider.validateRefreshToken(info.getRefreshToken()));
            if (queue.isEmpty()) {
                origin.remove(userId, queue);
            }
        });
        log.debug("만료된 JWT 정보 정리 완료");
    }
}
