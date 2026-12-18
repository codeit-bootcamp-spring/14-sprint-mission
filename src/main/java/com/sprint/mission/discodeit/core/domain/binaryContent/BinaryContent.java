package com.sprint.mission.discodeit.core.domain.binaryContent;

import com.sprint.mission.discodeit.core.domain.base.BaseEntity;
import com.sprint.mission.discodeit.core.domain.base.BaseUpdatableEntity;
import jakarta.persistence.*;

import lombok.AccessLevel;

import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 이미지, 파일 등 바이너리 데이터를 표현하는 도메인 모델입니다. 사용자의 프로필 이미지, 메시지에 첨부된 파일을 저장하기 위해 활용합니다.
 *
 */
@Entity
@Table(name = "binary_contents")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BinaryContent extends BaseUpdatableEntity {
    @Column(length = 255, nullable = false)
    private String fileName;
    @Column(nullable = false)
    private Long size;
    @Column(length = 100, nullable = false)
    private String contentType;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BinaryContentStatus status;

    private BinaryContent(String fileName, String contentType, byte[] bytes) {
        super();
        this.fileName = fileName;
        this.size = (long) bytes.length;
        this.contentType = contentType;
        this.status = BinaryContentStatus.PROCESSING;
    }

    public static BinaryContent of(String fileName, String contentType, byte[] bytes) {
        return new BinaryContent(fileName, contentType, bytes);
    }

    public void updateStatus(BinaryContentStatus status) {
        this.status = status;
    }
}
