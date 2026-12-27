package com.sprint.mission.discodeit.notification.adapter;

import com.sprint.mission.discodeit.auth.adapter.security.CustomUserDetails;
import com.sprint.mission.discodeit.notification.application.dto.NotificationDto;
import com.sprint.mission.discodeit.notification.application.provided.command.NotificationRemover;
import com.sprint.mission.discodeit.notification.application.provided.query.NotificationFinder;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationApiController {

  private final NotificationFinder notificationFinder;
  private final NotificationRemover notificationRemover;

  @GetMapping
  public ResponseEntity<List<NotificationDto>> getAll(
      @AuthenticationPrincipal CustomUserDetails principal
  ) {
    List<NotificationDto> notificationDtos = notificationFinder.getAllByReceiverId(
        principal.getUserId());
    return ResponseEntity.ok(notificationDtos);
  }

  @DeleteMapping("/{notificationsId}")
  public ResponseEntity<Void> remove(
      @PathVariable UUID notificationsId,
      @AuthenticationPrincipal CustomUserDetails principal
  ) {
    notificationRemover.remove(
        notificationsId,
        principal.getUserId()
    );

    return ResponseEntity.noContent().build();
  }

}
