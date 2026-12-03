package com.sprint.mission.discodeit.core.application.binarycontent.service;

import com.sprint.mission.discodeit.adapter.out.storage.StorageException;
import com.sprint.mission.discodeit.core.application.binarycontent.port.in.BinaryContentArchiver;
import com.sprint.mission.discodeit.core.application.binarycontent.port.out.BinaryContentPort;
import com.sprint.mission.discodeit.core.application.binarycontent.port.out.BinaryContentStoragePort;
import com.sprint.mission.discodeit.core.domain.binaryContent.BinaryContent;
import com.sprint.mission.discodeit.core.domain.binaryContent.BinaryContentException;
import com.sprint.mission.discodeit.core.domain.binaryContent.BinaryContentExceptionType;
import com.sprint.mission.discodeit.core.domain.binaryContent.BinaryContentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BinaryContentUploadService implements BinaryContentArchiver {

    private final BinaryContentPort binaryContents;
    private final BinaryContentStoragePort storage;

    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = BinaryContentException.class)
    public UUID upload(UUID binaryContentId, byte[] content) {
        try {
            UUID uploadedId = storage.put(binaryContentId, content);
            BinaryContent uploaded = binaryContents.get(uploadedId);
            uploaded.updateStatus(BinaryContentStatus.SUCCESS);
            return uploadedId;
        } catch (StorageException e) {
            BinaryContent failed = binaryContents.get(binaryContentId);
            failed.updateStatus(BinaryContentStatus.FAIL);
            throw new BinaryContentException(BinaryContentExceptionType.FILE_UPLOAD_FAILED, Map.of("id", binaryContentId));
        }
    }
}
