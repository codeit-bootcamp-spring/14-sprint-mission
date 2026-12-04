package com.sprint.mission.discodeit.security;

import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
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

    /**
     * 메시지가 없으면 권한 검사를 통과시키지 않고 바로 404(MessageNotFound)를 던집니다.
     * 메시지가 있으면 작성자 본인인지만 확인합니다. (엔티티를 읽지 않고 exists 쿼리 한 번)
     */
    @Transactional(readOnly = true)
    public boolean isAuthor(UUID messageId, UUID userId) {
        if (!messageRepository.existsById(messageId)) {
            throw MessageNotFoundException.withId(messageId);
        }
        return messageRepository.existsByIdAndAuthorId(messageId, userId);
    }
}
