package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.NotificationApi;
import com.sprint.mission.discodeit.dto.data.NotificationDto;
import com.sprint.mission.discodeit.security.DiscodeitUserDetails;
import com.sprint.mission.discodeit.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/notifications")
public class NotificationController implements NotificationApi {

    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<List<NotificationDto>> findAll(
            @AuthenticationPrincipal DiscodeitUserDetails userDetails) {
        UUID receiverId = userDetails.getUserDto().id();
        log.info("알림 목록 조회 요청: receiverId={}", receiverId);
        return ResponseEntity.ok(notificationService.findAllByReceiverId(receiverId));
    }

    @DeleteMapping("/{notificationId}")
    public ResponseEntity<Void> delete(
            @PathVariable("notificationId") UUID notificationId,
            @AuthenticationPrincipal DiscodeitUserDetails userDetails
    ) {
        UUID receiverId = userDetails.getUserDto().id();
        log.info("알림 삭제 요청: id={}, receiverId={}", notificationId, receiverId);
        notificationService.delete(notificationId, receiverId);
        return ResponseEntity.noContent().build();
    }
}
