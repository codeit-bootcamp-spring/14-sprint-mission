package com.sprint.mission.discodeit.binaryContent.event;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sprint.mission.discodeit.binaryContent.application.BinaryContentService;
import com.sprint.mission.discodeit.binaryContent.domain.BinaryContentStatus;
import com.sprint.mission.discodeit.binaryContent.storage.BinaryContentStorage;

@ExtendWith(MockitoExtension.class)
class BinaryContentEventListenerTest {

    @Mock
    private BinaryContentStorage binaryContentStorage;
    @Mock
    private BinaryContentService binaryContentService;

    @InjectMocks
    private BinaryContentEventListener listener;

    @Test
    @DisplayName("성공 - 바이너리 데이터를 저장한 뒤 상태를 SUCCESS로 바꾼다")
    void on_success() {
        UUID id = UUID.randomUUID();
        byte[] bytes = {1, 2, 3};

        listener.on(new BinaryContentCreatedEvent(id, bytes));

        InOrder inOrder = inOrder(binaryContentStorage, binaryContentService);
        inOrder.verify(binaryContentStorage).put(id, bytes);
        inOrder.verify(binaryContentService).updateStatus(id, BinaryContentStatus.SUCCESS);
        then(binaryContentService).should(never()).updateStatus(any(), org.mockito.ArgumentMatchers.eq(BinaryContentStatus.FAIL));
    }

    @Test
    @DisplayName("실패 - 저장소에서 예외가 나면 상태를 FAIL로 바꾸고, 예외를 밖으로 던지지 않는다")
    void on_storageFails() {
        UUID id = UUID.randomUUID();
        byte[] bytes = {1, 2, 3};
        given(binaryContentStorage.put(id, bytes)).willThrow(new RuntimeException("S3 연결 실패"));

        listener.on(new BinaryContentCreatedEvent(id, bytes));

        then(binaryContentService).should().updateStatus(id, BinaryContentStatus.FAIL);
        then(binaryContentService).should(never()).updateStatus(any(), org.mockito.ArgumentMatchers.eq(BinaryContentStatus.SUCCESS));
    }
}
