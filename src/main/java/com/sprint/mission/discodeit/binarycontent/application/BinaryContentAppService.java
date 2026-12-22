package com.sprint.mission.discodeit.binarycontent.application;

import com.sprint.mission.discodeit.binarycontent.application.dto.BinaryContentDto;
import com.sprint.mission.discodeit.binarycontent.application.provided.command.BinaryContentChecker;
import com.sprint.mission.discodeit.binarycontent.application.provided.query.BinaryContentDownloader;
import com.sprint.mission.discodeit.binarycontent.application.provided.query.BinaryContentFinder;
import com.sprint.mission.discodeit.binarycontent.application.required.BinaryContentStorage;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BinaryContentAppService implements BinaryContentDownloader, BinaryContentChecker {

  private final BinaryContentStorage binaryContentStorage;
  private final BinaryContentFinder binaryContentFinder;

  @Override
  public ResponseEntity<?> download(UUID binaryContentId) {
    BinaryContentDto binaryContentDto = binaryContentFinder.getById(binaryContentId);

    return binaryContentStorage.download(binaryContentDto);
  }

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void checkAndMarkSucceeded(UUID id) {
    binaryContentFinder.findById(id).uploadSucceeded();
  }

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void checkAndMarkFailed(UUID id) {
    binaryContentFinder.findById(id).uploadFailed();
  }
}
