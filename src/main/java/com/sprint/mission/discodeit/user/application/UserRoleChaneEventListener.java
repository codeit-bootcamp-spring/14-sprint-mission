package com.sprint.mission.discodeit.user.application;

import com.sprint.mission.discodeit.user.domain.event.RoleUpdatedEvent;
import com.sprint.mission.discodeit.user.domain.repository.RoleChangeRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@RequiredArgsConstructor
@Component
public class UserRoleChaneEventListener {
  private final RoleChangeRepository roleChangeRepository;

  @Retryable(retryFor = RedisConnectionFailureException.class, backoff = @Backoff(delay = 200))
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void on(RoleUpdatedEvent event){
    roleChangeRepository.markChanged(event.userId(), Instant.now());
  }

  @Recover
  public void recover(RedisConnectionFailureException e, RoleUpdatedEvent event) {
    log.error("권한 변경 레디스 저장 실패 > userId={}", event.userId(), e);
  }
}
