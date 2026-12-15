package com.sprint.mission.discodeit.Controller;

import com.sprint.mission.discodeit.dto.notification.NotificationDto;
import com.sprint.mission.discodeit.security.DiscodeitUserDetails;
import com.sprint.mission.discodeit.service.IService.NotificationService;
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
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<List<NotificationDto>> findAll(
        @AuthenticationPrincipal DiscodeitUserDetails principal) {
        return ResponseEntity.ok(
            notificationService.findAllByReceiverId(principal.getUserDto().id()));
    }

    @DeleteMapping("/{notificationId}")
    public ResponseEntity<Void> delete(
        @AuthenticationPrincipal DiscodeitUserDetails principal,
        @PathVariable UUID notificationId) {
        notificationService.delete(notificationId, principal.getUserDto().id());
        return ResponseEntity.noContent().build();
    }
}