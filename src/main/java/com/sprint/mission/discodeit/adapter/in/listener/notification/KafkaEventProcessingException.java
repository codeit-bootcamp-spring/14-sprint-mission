package com.sprint.mission.discodeit.adapter.in.listener.notification;

public final class KafkaEventProcessingException extends RuntimeException {

    public KafkaEventProcessingException(String topic, Throwable cause) {
        super("[Kafka 이벤트 처리 실패] topic=%s".formatted(topic), cause);
    }
}
