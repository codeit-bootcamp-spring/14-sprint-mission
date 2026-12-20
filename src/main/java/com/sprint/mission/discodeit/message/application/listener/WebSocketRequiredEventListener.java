package com.sprint.mission.discodeit.message.application.listener;

import com.sprint.mission.discodeit.message.api.event.MessageCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class WebSocketRequiredEventListener {

    private final SimpMessagingTemplate messagingTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleMessage(MessageCreatedEvent event) {
        /* event에 담긴 채널을 구독하는 클라이언트 들에게 */
        String destination = "/sub/channels." + event.channelId() + ".messages";
        /* destination의 값을 보고, 거기에 메시지 dto를 빵 쏴버림
         * /sub/channels... 이런식으로 보내기 때문에 아까 설정한 심플브로커가 잡음 */
        messagingTemplate.convertAndSend(destination, event.messageDto());
    }
}
