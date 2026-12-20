package com.sprint.mission.discodeit.binarycontent.infra;

import com.sprint.mission.discodeit.binarycontent.domain.BinaryContent;
import com.sprint.mission.discodeit.binarycontent.domain.BinaryContentStorage;
import com.sprint.mission.discodeit.binarycontent.domain.exception.FileError;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

@Component
@ConditionalOnProperty(name = "discodeit.storage.type", havingValue = "s3")
public class S3BinaryContentStorage implements BinaryContentStorage {

  private final S3Client s3Client;
  private final S3Presigner presigner;
  private final S3BinaryContentUploader uploader;
  private final String bucket;
  private final Duration expiration;

  public S3BinaryContentStorage(
      S3Client s3Client,
      S3Presigner presigner,
      S3BinaryContentUploader uploader,
      @Value("${discodeit.storage.s3.bucket}") String bucket,
      @Value("${discodeit.storage.s3.presigned-url-expiration}") long expirationSeconds
  ) {
    this.s3Client = s3Client;
    this.presigner = presigner;
    this.uploader = uploader;
    this.bucket = bucket;
    this.expiration = Duration.ofSeconds(expirationSeconds);
  }

  @Override
  public UUID put(UUID id, byte[] bytes) {
    uploader.upload(id, bytes);
    return id;
  }

  @Override
  public InputStream get(UUID id) {
    try {
      return s3Client.getObject(
          GetObjectRequest.builder().bucket(bucket).key(id.toString()).build());
    } catch (SdkException e) {
      throw new FileError();
    }
  }

  @Override
  public ResponseEntity<?> download(BinaryContent binaryContent) {
    String disposition = ContentDisposition.attachment()
        .filename(binaryContent.getFileName(), StandardCharsets.UTF_8).build().toString();
    var request = GetObjectRequest.builder()
        .bucket(bucket).key(binaryContent.getId().toString())
        .responseContentType(binaryContent.getContentType())
        .responseContentDisposition(disposition).build();
    var presigned = presigner.presignGetObject(GetObjectPresignRequest.builder()
        .signatureDuration(expiration).getObjectRequest(request).build());
    return ResponseEntity.status(HttpStatus.FOUND)
        .location(URI.create(presigned.url().toString())).build();
  }
}
