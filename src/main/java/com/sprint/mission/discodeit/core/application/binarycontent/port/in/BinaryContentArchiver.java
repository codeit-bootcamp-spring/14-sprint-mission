package com.sprint.mission.discodeit.core.application.binarycontent.port.in;

import java.util.UUID;

public interface BinaryContentArchiver {
    UUID upload(UUID binaryContentId, byte[] content);
}
