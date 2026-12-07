package com.sprint.mission.discodeit.binaryContent.dto;

import java.util.UUID;

import com.sprint.mission.discodeit.binaryContent.domain.BinaryContentStatus;

public record BinaryContentDto(
    UUID id,
    String fileName,
    Long size,
    String contentType,
    BinaryContentStatus status
) {
}
