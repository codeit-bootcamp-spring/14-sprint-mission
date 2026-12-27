package com.sprint.mission.discodeit.auth.adapter.security.jwt;

import com.sprint.mission.discodeit.auth.adapter.security.jwt.JwtTokenProvider.TokenUse;
import com.sprint.mission.discodeit.auth.application.dto.JwtInformation;
import com.sprint.mission.discodeit.auth.application.provided.JwtRegistry;
import com.sprint.mission.discodeit.common.exception.DiscodeitRuntimeException;
import com.sprint.mission.discodeit.common.exception.ErrorCode;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class InMemoryJwtRegistry implements JwtRegistry {

  private final Map<UUID, Queue<JwtInformation>> origin = new ConcurrentHashMap<>();
  private final int maxActiveJwtCount = 1;
  private final JwtTokenProvider tokenProvider;

  @Override
  public void registerJwtInformation(JwtInformation information) {
    UUID userId = information.userDto().id();

    origin.compute(userId, (id, current) -> {
      Queue<JwtInformation> updated = current == null ?
          new ConcurrentLinkedQueue<>() : new ConcurrentLinkedQueue<>(current);

      updated.add(information);

      while (updated.size() > maxActiveJwtCount) {
        updated.remove();
      }
      return updated;
    });
  }

  @Override
  public void invalidateJwtInformationByUserId(UUID userId) {
    origin.remove(userId);
  }

  @Override
  public void invalidateJwtInformationByRefreshToken(String refreshToken) {
    origin.forEach((userId, queue) -> {
      JwtInformation active = queue.peek();
      if (active != null && refreshToken.equals(active.refreshToken())) {
        origin.remove(userId, queue);
      }
    });
  }

  @Override
  public boolean hasActiveJwtInformationByUserId(UUID userId) {
    Queue<JwtInformation> current = origin.get(userId);
    return validRefreshToken(userId, current == null ? null : current.peek());
  }


  @Override
  public boolean hasActiveJwtInformationByRefreshToken(String refreshToken) {
    return origin.values().stream()
        .map(Queue::element)
        .anyMatch(infos -> refreshToken.equals(infos.refreshToken()));

  }

  @Override
  public boolean hasActiveJwtInformationByAccessToken(UUID userId, String accessToken) {
    Queue<JwtInformation> current = origin.get(userId);

    if (current == null) {
      return false;
    }

    JwtInformation active = current.peek();

    return active != null && accessToken.equals(active.accessToken());

  }

  @Override
  public boolean rotateJwtInformation(String refreshToken, JwtInformation newInformation) {
    UUID userId = newInformation.userDto().id();
    Queue<JwtInformation> current = origin.get(userId);

    if (current == null) {
      return false;
    }

    JwtInformation active = current.peek();
    if (active == null || !refreshToken.equals(active.refreshToken())) {
      return false;
    }

    Queue<JwtInformation> replacement = new ConcurrentLinkedQueue<>();
    replacement.add(newInformation);
    return origin.replace(userId, current, replacement);

  }

  @Scheduled(fixedDelay = 1000 * 60 * 5)
  @Override
  public void clearExpiredJwtInformation() {
    origin.forEach((userId, queue) -> {
      if (!validRefreshToken(userId, queue.peek())) {
        origin.remove(userId, queue);
      }
    });
  }


  private boolean validRefreshToken(UUID userId, JwtInformation information) {
    if (information == null) {
      return false;
    }

    try {
      UUID tokenUserId = tokenProvider.verify(information.refreshToken(), TokenUse.REFRESH);
      return userId.equals(tokenUserId);
    } catch (DiscodeitRuntimeException e) {
      if (e.getErrorCode() == ErrorCode.INVALID_JWT) {
        return false;
      }
      throw e;
    }
  }
}
