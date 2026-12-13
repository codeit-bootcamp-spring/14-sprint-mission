package com.sprint.mission.discodeit.user.security;

import com.sprint.mission.discodeit.global.security.JwtPrincipal;
import com.sprint.mission.discodeit.global.security.exception.InvalidTokenException;
import com.sprint.mission.discodeit.user.domain.repository.RoleChangeRepository;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class RoleChangeChecker {
  private final RoleChangeRepository roleChangeRepository;

  public boolean isValid(){
    var principal = (JwtPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

    Optional<Instant> changeAt = roleChangeRepository.findChangeAt(principal.userId());
    if(changeAt.isPresent() && principal.issuedAt().isBefore(changeAt.get()))
      throw new InvalidTokenException("권한이 변경되었습니다. 다시 발급받아주세요.");

    return true;
  }
}
