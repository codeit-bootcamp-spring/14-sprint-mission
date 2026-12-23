package com.sprint.mission.discodeit.binaryContent.storage;

import java.util.UUID;

import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BinaryContentUploader {

    private final BinaryContentStorage binaryContentStorage;

    @Retryable(maxRetries = 3, delay = 1000, multiplier = 2)
    public void upload(UUID binaryContentId, byte[] bytes) {
        binaryContentStorage.put(binaryContentId, bytes);
    }
}
