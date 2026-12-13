package com.sprint.mission.discodeit.binarycontent.infra;

import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Slf4j
@Component
@ConditionalOnProperty(name = "discodeit.storage.type", havingValue = "s3")
public class S3BinaryContentUploader {

  private final S3Client s3Client;
  private final String bucket;

  public S3BinaryContentUploader(
      S3Client s3Client,
      @Value("${discodeit.storage.s3.bucket}") String bucket
  ) {
    this.s3Client = s3Client;
    this.bucket = bucket;
  }

  @Retryable(
      includes = SdkException.class,
      maxRetries = 3,
      delay = 1000L,
      multiplier = 2.0
  )
  public void upload(UUID id, byte[] bytes) {
    log.info("S3 파일 업로드 시도 - binaryContentId={}", id);
    s3Client.putObject(
        PutObjectRequest.builder().bucket(bucket).key(id.toString()).build(),
        RequestBody.fromBytes(bytes)
    );
  }
}
