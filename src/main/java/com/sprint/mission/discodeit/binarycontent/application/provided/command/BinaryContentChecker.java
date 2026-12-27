package com.sprint.mission.discodeit.binarycontent.application.provided.command;

import java.util.UUID;

public interface BinaryContentChecker {

  void checkAndMarkSucceeded(UUID id);

  void checkAndMarkFailed(UUID id);

}
