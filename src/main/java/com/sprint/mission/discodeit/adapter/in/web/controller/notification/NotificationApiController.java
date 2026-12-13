package com.sprint.mission.discodeit.adapter.in.web.controller.notification;

import com.sprint.mission.discodeit.adapter.in.web.common.security.principal.CustomUserDetails;
import com.sprint.mission.discodeit.adapter.in.web.controller.notification.dto.NotificationDto;
import com.sprint.mission.discodeit.core.application.notification.port.in.NotificationUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationApiController {

    private final NotificationUseCase useCase;

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<NotificationDto> get(@AuthenticationPrincipal CustomUserDetails userDetails) {
        UUID userId = userDetails.getUserId();
        return useCase.getByUserId(userId).stream()
                .map(NotificationDto::from)
                .toList();
    }

    @DeleteMapping("/{notificationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID notificationId,
                       @AuthenticationPrincipal CustomUserDetails userDetails) {
        useCase.delete(notificationId, userDetails.getUserId());
    }
}
