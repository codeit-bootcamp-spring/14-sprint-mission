package com.sprint.mission.discodeit.binarycontent.domain;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@Getter
@RequiredArgsConstructor
public enum ContentStatus {
  PROCESSING,
  FAIL,
  SUCCESS
}