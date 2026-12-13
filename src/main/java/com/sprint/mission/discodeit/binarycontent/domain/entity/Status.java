package com.sprint.mission.discodeit.binarycontent.domain.entity;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public enum Status {
  PROCESSING("업로드 중"),
  SUCCESS("업로드 완료"),
  FAIL("업로드 실패");

  private final String description;
}
