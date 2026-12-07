package com.sprint.mission.discodeit.binaryContent.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;
import org.springframework.context.ApplicationEventPublisher;

import com.sprint.mission.discodeit.binaryContent.application.BinaryContentService;
import com.sprint.mission.discodeit.binaryContent.domain.BinaryContentStatus;
import com.sprint.mission.discodeit.binaryContent.storage.BinaryContentUploader;
import com.sprint.mission.discodeit.notification.event.S3UploadFailedEvent;

/**
 * 리스너만 따로 떼어 본다. 재시도는 BinaryContentUploader(스프링 프록시)가 하는 일이라 여기서는 가짜로 두고,
 * "업로더가 끝내 실패했을 때 리스너가 무엇을 하는가"만 확인한다. 실제 재시도는 통합 테스트에서 확인한다.
 */
@ExtendWith(MockitoExtension.class)
class BinaryContentEventListenerTest {

    @Mock
    private BinaryContentUploader binaryContentUploader;
    @Mock
    private BinaryContentService binaryContentService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private BinaryContentEventListener listener;

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    @DisplayName("성공 - 업로드한 뒤 상태를 SUCCESS로 바꾸고, 실패 이벤트는 발행하지 않는다")
    void on_success() {
        UUID id = UUID.randomUUID();
        byte[] bytes = {1, 2, 3};

        listener.on(new BinaryContentCreatedEvent(id, bytes));

        InOrder inOrder = inOrder(binaryContentUploader, binaryContentService);
        inOrder.verify(binaryContentUploader).upload(id, bytes);
        inOrder.verify(binaryContentService).updateStatus(id, BinaryContentStatus.SUCCESS);
        then(binaryContentService).should(never()).updateStatus(any(), eq(BinaryContentStatus.FAIL));
        then(eventPublisher).should(never()).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("실패 - 업로드가 끝내 실패하면 상태를 FAIL로 바꾸고, 예외를 밖으로 던지지 않는다")
    void on_uploadFails() {
        UUID id = UUID.randomUUID();
        byte[] bytes = {1, 2, 3};
        willThrow(new RuntimeException("S3 연결 실패")).given(binaryContentUploader).upload(id, bytes);

        listener.on(new BinaryContentCreatedEvent(id, bytes));

        then(binaryContentService).should().updateStatus(id, BinaryContentStatus.FAIL);
        then(binaryContentService).should(never()).updateStatus(any(), eq(BinaryContentStatus.SUCCESS));
    }

    @Test
    @DisplayName("실패 - 실패 이벤트에 BinaryContentId, MDC의 Request ID, 예외 메시지를 담아 발행한다")
    void on_uploadFails_publishesFailedEvent() {
        UUID id = UUID.randomUUID();
        byte[] bytes = {1, 2, 3};
        MDC.put("requestId", "req-1234");
        willThrow(new RuntimeException("S3 연결 실패")).given(binaryContentUploader).upload(id, bytes);

        listener.on(new BinaryContentCreatedEvent(id, bytes));

        ArgumentCaptor<S3UploadFailedEvent> captor = ArgumentCaptor.forClass(S3UploadFailedEvent.class);
        then(eventPublisher).should().publishEvent(captor.capture());
        assertThat(captor.getValue().binaryContentId()).isEqualTo(id);
        assertThat(captor.getValue().requestId()).isEqualTo("req-1234");
        assertThat(captor.getValue().errorMessage()).isEqualTo("S3 연결 실패");
    }
}
