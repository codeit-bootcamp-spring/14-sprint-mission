package com.sprint.mission.discodeit.notification.adapter.web;

import com.sprint.mission.discodeit.global.security.JwtPrincipal;
import com.sprint.mission.discodeit.notification.adapter.web.dto.NotificationResponse;
import com.sprint.mission.discodeit.notification.application.provided.NotificationQuery;
import com.sprint.mission.discodeit.notification.domain.Notification;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/notifications")
public class NotificationApiController {
    private final NotificationQuery notificationQuery;

    @GetMapping
    public ResponseEntity<List<NotificationResponse>> findNotifications(
        @AuthenticationPrincipal JwtPrincipal principal
    ) {
      List<NotificationResponse> response = notificationQuery.findAllByReceiverId(
          principal.userId());
      return ResponseEntity.status(HttpStatus.OK)
            .body(response);
    }

    @DeleteMapping("/{notificationId}")
    public ResponseEntity<Void> deleteNotification(
        @PathVariable UUID notificationId,
        @AuthenticationPrincipal JwtPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.NO_CONTENT)
            .build();
    }
}
