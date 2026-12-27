package com.sprint.mission.discodeit.storage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Slf4j
@Component
@ConditionalOnProperty(name = "discodeit.storage.type", havingValue = "s3")
@RequiredArgsConstructor
public class S3Uploader {

    private final S3Client s3Client;

    @Value("${discodeit.storage.s3.bucket}")
    private String bucket;

    @Retryable(
        predicate = TransientS3FailurePredicate.class,   // 일시적 실패만 재시도
        maxRetries = 3,     // 첫 시도 + 재시도 3번 = 최대 4번
        delay = 1000,       // 1초 → 2초 → 4초
        multiplier = 2
    )
    public void upload(String key, byte[] bytes) {
        log.debug("S3 업로드 시도: key={}", key);
        s3Client.putObject(
            PutObjectRequest.builder().bucket(bucket).key(key).build(),
            RequestBody.fromBytes(bytes));
    }
}