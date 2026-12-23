package com.sprint.mission.discodeit.binaryContent.application;

import java.util.List;
import java.util.UUID;

import com.sprint.mission.discodeit.binaryContent.domain.BinaryContentStatus;
import com.sprint.mission.discodeit.binaryContent.dto.BinaryContentCreateRequestDto;
import com.sprint.mission.discodeit.binaryContent.dto.BinaryContentDto;

public interface BinaryContentService {
    BinaryContentDto create(BinaryContentCreateRequestDto request);

    BinaryContentDto find(UUID id);

    List<BinaryContentDto> findAllByIdIn(List<UUID> ids);

    void delete(UUID id);

    void updateStatus(UUID id, BinaryContentStatus status);

    //    BinaryContentDownloadResponse download(UUID binaryContentId);
}
