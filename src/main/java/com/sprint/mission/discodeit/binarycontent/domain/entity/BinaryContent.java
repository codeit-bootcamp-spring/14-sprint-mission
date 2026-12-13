package com.sprint.mission.discodeit.binarycontent.domain.entity;

import com.sprint.mission.discodeit.baseentity.BaseUpdatableEntity;
import com.sprint.mission.discodeit.global.exception.CustomErrorCode;
import com.sprint.mission.discodeit.global.exception.CustomException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Builder(access = AccessLevel.PRIVATE)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Entity
@Table(name = "binary_contents")
public class BinaryContent extends BaseUpdatableEntity {
    @Column(name = "file_name", nullable = false)
    String fileName;

    @Column(nullable = false)
    long size;

    @Column(name = "content_type", nullable = false)
    String contentType;

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    Status status;

    static public BinaryContent init(String fileName, long size, String contentType){
        return BinaryContent.builder()
            .fileName(fileName)
            .size(size)
            .contentType(contentType)
            .status(Status.PROCESSING)
            .build();
    }

    public void updateStatus(Status status){
      validateUpdatable(status);
      this.status = status;
    }

    private void validateUpdatable(Status status){
      if(status == null || this.status != Status.PROCESSING){
        throw new CustomException(CustomErrorCode.FILE_NOT_UPDATABLE);
      }
    }
}
