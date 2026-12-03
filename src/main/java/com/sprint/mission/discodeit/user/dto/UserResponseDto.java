package com.sprint.mission.discodeit.user.dto;

import java.time.Instant;
import java.util.UUID;

import com.sprint.mission.discodeit.binaryContent.domain.BinaryContent;

import jakarta.annotation.Nullable;

public record UserResponseDto(
    UUID id,
    Instant createdAt,
    Instant updatedAt,
    @Nullable
    ProfileResponse profile,
    String username,
    String email,
    boolean online
) {

    public record ProfileResponse(UUID id, String fileName, Long size, String contentType) {
        public static ProfileResponse from(BinaryContent binaryContent) {
            if (binaryContent == null)
                return null;
            return new ProfileResponse(
                binaryContent.getId(),
                binaryContent.getFileName(),
                binaryContent.getSize(),
                binaryContent.getContentType()
            );
        }
    }
}
