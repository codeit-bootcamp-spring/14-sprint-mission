package com.sprint.mission.discodeit.binarycontent.domain;

import com.sprint.mission.discodeit.common.domain.BaseUpdatableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@Entity
@Table(name = "binary_contents")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BinaryContent extends BaseUpdatableEntity {

  @Column(name = "file_name", nullable = false, length = 255)
  String fileName;
  @Column(name = "size", nullable = false)
  Long size;
  @Column(name = "content_type", nullable = false, length = 100)
  String contentType;
  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 20)
  ContentStatus status;

  private BinaryContent(String fileName, Long size, String contentType) {
    this.fileName = fileName;
    this.size = size;
    this.contentType = contentType;
    this.status = ContentStatus.PROCESSING;
  }

  public void uploadSucceeded() {
    this.status = ContentStatus.SUCCESS;
  }

  public void uploadFailed() {
    this.status = ContentStatus.FAIL;
  }

  public static BinaryContent create(String fileName, Long size, String contentType) {
    return new BinaryContent(fileName, size, contentType);
  }

}
