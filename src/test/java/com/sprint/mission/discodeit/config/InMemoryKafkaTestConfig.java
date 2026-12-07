package com.sprint.mission.discodeit.config;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import java.util.concurrent.CompletableFuture;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;

import com.sprint.mission.discodeit.notification.event.kafka.NotificationRequiredTopicListener;

/**
 * 테스트에는 Kafka 브로커가 없다. 그래서 진짜 KafkaTemplate 대신,
 * "보낸 글자를 곧바로 토픽 리스너에게 건네주는" 가짜 KafkaTemplate을 쓴다. (브로커만 건너뛰는 우체통)
 *
 *   Spring 이벤트 → KafkaProduceRequiredEventListener → [가짜 Kafka] → NotificationRequiredTopicListener → 알림 저장
 *
 * JSON 변환, 알림 저장, 캐시 비우기는 전부 진짜 코드가 실행된다. 진짜 브로커를 거치는 구간만 빠진다.
 * 이 클래스는 @SpringBootTest가 컴포넌트 스캔으로 자동으로 읽는다 (@WebMvcTest, @DataJpaTest에는 적용되지 않는다).
 * 토픽 구독(@KafkaListener)은 application-test.yaml의 spring.kafka.listener.auto-startup=false로 꺼 둔다.
 */
@Configuration
public class InMemoryKafkaTestConfig {

    @Bean
    @SuppressWarnings("unchecked")
    public KafkaTemplate<String, String> kafkaTemplate(ObjectProvider<NotificationRequiredTopicListener> listener) {
        KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
        given(kafkaTemplate.send(anyString(), anyString())).willAnswer(invocation -> {
            String topic = invocation.getArgument(0);
            String payload = invocation.getArgument(1);
            try {
                deliver(listener.getObject(), topic, payload);
                return CompletableFuture.completedFuture(null);
            } catch (RuntimeException e) {
                return CompletableFuture.failedFuture(e);
            }
        });
        return kafkaTemplate;
    }

    private void deliver(NotificationRequiredTopicListener listener, String topic, String payload) {
        switch (topic) {
            case "discodeit.MessageCreatedEvent" -> listener.onMessageCreatedEvent(payload);
            case "discodeit.RoleUpdatedEvent" -> listener.onRoleUpdatedEvent(payload);
            case "discodeit.S3UploadFailedEvent" -> listener.onS3UploadFailedEvent(payload);
            default -> throw new IllegalArgumentException("구독하는 리스너가 없는 토픽: " + topic);
        }
    }
}
