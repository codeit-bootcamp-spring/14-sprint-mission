package com.sprint.mission.discodeit.storage.s3;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.sprint.mission.discodeit.event.message.S3UploadFailedEvent;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.*;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.resilience.annotation.Retryable;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

class S3RetryMigrationTest {
  private AnnotationConfigApplicationContext context;
  private S3Client client;
  private ApplicationEventPublisher publisher;
  private S3BinaryContentStorage storage;
  private final UUID id = UUID.randomUUID();
  private final byte[] bytes = {1, 2, 3};

  @Configuration(proxyBeanMethods = false)
  @EnableResilientMethods
  static class RetryConfiguration {
    @Bean S3UploadExecutor executor() { return new S3UploadExecutor(); }
  }

  @BeforeEach
  void setUp() {
    context = new AnnotationConfigApplicationContext(RetryConfiguration.class);
    client = mock(S3Client.class);
    publisher = mock(ApplicationEventPublisher.class);
    storage = new S3BinaryContentStorage("test", "test", "ap-northeast-2", "test-bucket",
        publisher, context.getBean(S3UploadExecutor.class)) {
      @Override protected S3Client getS3Client() { return client; }
    };
  }

  @AfterEach
  void tearDown() { context.close(); }

  @Test
  void successStopsAfterFirstAttempt() {
    when(client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
        .thenReturn(PutObjectResponse.builder().build());
    assertThat(storage.put(id, bytes)).isEqualTo(id);
    verify(client).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    verifyNoInteractions(publisher);
  }

  @Test
  void transientFailureSucceedsOnThirdAttemptWithoutRecovery() {
    S3Exception failure = (S3Exception) S3Exception.builder().message("temporary").statusCode(503).build();
    when(client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
        .thenThrow(failure).thenThrow(failure).thenReturn(PutObjectResponse.builder().build());
    assertThat(storage.put(id, bytes)).isEqualTo(id);
    verify(client, times(3)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    verifyNoInteractions(publisher);
  }

  @Test
  void exhaustedRetriesPublishOneFailureEventAndRethrow() {
    S3Exception failure = (S3Exception) S3Exception.builder().message("unavailable").statusCode(503).build();
    when(client.putObject(any(PutObjectRequest.class), any(RequestBody.class))).thenThrow(failure);
    assertThatThrownBy(() -> storage.put(id, bytes)).isInstanceOf(RuntimeException.class)
        .hasCause(failure);
    verify(client, times(3)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    var event = ArgumentCaptor.forClass(S3UploadFailedEvent.class);
    verify(publisher).publishEvent(event.capture());
    assertThat(event.getValue().getBinaryContentId()).isEqualTo(id);
    assertThat(event.getValue().getE()).isSameAs(failure);
    verifyNoMoreInteractions(publisher);
  }

  @Test
  void nonS3FailureIsNotRetriedOrRecovered() {
    var failure = new IllegalArgumentException("invalid input");
    when(client.putObject(any(PutObjectRequest.class), any(RequestBody.class))).thenThrow(failure);
    assertThatThrownBy(() -> storage.put(id, bytes)).isSameAs(failure);
    verify(client).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    verifyNoInteractions(publisher);
  }

  @Test
  void productionRetryPolicyPreservesThreeAttemptsAndExponentialBackoff() throws Exception {
    Retryable policy = S3UploadExecutor.class
        .getMethod("put", S3Client.class, String.class, UUID.class, byte[].class)
        .getAnnotation(Retryable.class);
    assertThat(policy.maxRetries()).isEqualTo(2);
    assertThat(policy.delay()).isEqualTo(1000);
    assertThat(policy.multiplier()).isEqualTo(2);
    assertThat(policy.maxDelay()).isEqualTo(30000);
    assertThat(policy.includes()).containsExactly(S3Exception.class);
  }
}
