package com.sprint.mission.discodeit.auth.adapter.security;

import com.sprint.mission.discodeit.auth.application.provided.JwtRegistry;
import com.sprint.mission.discodeit.user.application.dto.RoleUpdatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class UserRoleChangedSessionListener {

  private final JwtRegistry jwtRegistry;

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onRoleChanged(RoleUpdatedEvent event) {
    jwtRegistry.invalidateJwtInformationByUserId(event.userId());
  }
}
