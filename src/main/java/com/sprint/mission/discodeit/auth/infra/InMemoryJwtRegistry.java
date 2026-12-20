package com.sprint.mission.discodeit.auth.infra;

import com.sprint.mission.discodeit.auth.api.event.UserOnlineStatusChangedEvent;
import com.sprint.mission.discodeit.auth.domain.JwtInformation;
import com.sprint.mission.discodeit.auth.domain.JwtRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InMemoryJwtRegistry implements JwtRegistry {

  // <userId, Queue<JwtInformation>>
  private final Map<UUID, Queue<JwtInformation>> origin = new ConcurrentHashMap<>();
  private final int maxActiveJwtCount = 1;
  private final JwtTokenProvider jwtTokenProvider;
  private final ApplicationEventPublisher eventPublisher;

  @Override
  public void registerJwtInformation(JwtInformation jwtInformation) {
    UUID userId = jwtInformation.getUserDto().id();
    AtomicBoolean wasOffline = new AtomicBoolean(false);

    origin.compute(userId, (key, queue) -> {
      if (queue == null || queue.isEmpty()) {
        wasOffline.set(true);
        queue = new ConcurrentLinkedQueue<>();
      }
      while (queue.size() >= maxActiveJwtCount) {
        queue.poll();
      }
      queue.offer(jwtInformation);
      return queue;
    });

    if (wasOffline.get()) {
      eventPublisher.publishEvent(new UserOnlineStatusChangedEvent(userId, true));
    }
  }

  @Override
  public void invalidateJwtInformationByUserId(UUID userId) {
    Queue<JwtInformation> removed = origin.remove(userId);
    if (removed != null && !removed.isEmpty()) {
      eventPublisher.publishEvent(new UserOnlineStatusChangedEvent(userId, false));
    }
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
    origin.computeIfPresent(newJwtInformation.getUserDto().id(), (key, queue) -> {
      queue.stream()
          .filter(info -> info.getRefreshToken().equals(refreshToken))
          .findFirst()
          .ifPresent(info -> info.rotate(
              newJwtInformation.getAccessToken(),
              newJwtInformation.getRefreshToken()
          ));
      return queue;
    });
  }

  @Scheduled(fixedDelay = 1000 * 60 * 5)
  @Override
  public void clearExpiredJwtInformation() {
    List<UUID> expiredUserIds = new ArrayList<>();
    origin.keySet().forEach(userId -> origin.computeIfPresent(userId, (key, queue) -> {
      queue.removeIf(info -> !jwtTokenProvider.validateAccessToken(info.getAccessToken())
          && !jwtTokenProvider.validateRefreshToken(info.getRefreshToken()));
      if (queue.isEmpty()) {
        expiredUserIds.add(userId);
        return null;
      }
      return queue;
    }));
    expiredUserIds.forEach(userId ->
        eventPublisher.publishEvent(new UserOnlineStatusChangedEvent(userId, false))
    );
  }
}
