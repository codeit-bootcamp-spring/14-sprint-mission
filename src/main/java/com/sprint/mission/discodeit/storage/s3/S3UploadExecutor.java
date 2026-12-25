package com.sprint.mission.discodeit.storage.s3;

import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Component
@ConditionalOnProperty(name = "discodeit.storage.type", havingValue = "s3")
public class S3UploadExecutor {

  // One initial attempt plus two retries; backoff is 1s, then 2s.
  @Retryable(includes = S3Exception.class, maxRetries = 2,
      delay = 1000, multiplier = 2, maxDelay = 30000)
  public UUID put(S3Client client, String bucket, UUID id, byte[] bytes) {
    client.putObject(PutObjectRequest.builder().bucket(bucket).key(id.toString()).build(),
        RequestBody.fromBytes(bytes));
    return id;
  }
}
