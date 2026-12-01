package com.sprint.mission.discodeit.security;

import com.sprint.mission.discodeit.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * SpEL에서 @messageSecurity.isAuthor(...)로 호출하는 권한 검사용 Bean입니다.
 */
@Component("messageSecurity")
@RequiredArgsConstructor
public class MessageSecurity {

    private final MessageRepository messageRepository;

    @Transactional(readOnly = true)
    public boolean isAuthor(UUID messageId, UUID userId) {
        return messageRepository.findById(messageId)
                .map(message -> message.getAuthor() != null && message.getAuthor().getId().equals(userId))
                //메시지가 없으면 여기서 막지 않고, 서비스에서 404(MessageNotFound)를 던지게 둡니다.
                .orElse(true);
    }
}
