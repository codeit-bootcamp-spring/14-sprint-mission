package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.dto.binarycontent.BinaryContentResponseDto;
import java.io.InputStream;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;

@Slf4j
@Component
@ConditionalOnProperty(name = "discodeit.storage.type", havingValue = "s3")
@RequiredArgsConstructor
public class S3BinaryContentStorage implements BinaryContentStorage {

    private final S3Client s3Client;
    private final S3Uploader s3Uploader;

    @Value("${discodeit.storage.s3.bucket}")
    private String bucket;

    @Override
    public UUID put(UUID binaryContentId, byte[] bytes) {
        log.debug("S3 업로드 시작: binaryContentId={}, size={} bytes", binaryContentId, bytes.length);
        s3Uploader.upload(binaryContentId.toString(), bytes);   // 재시도는 S3Uploader가 처리
        log.info("S3 업로드 완료: binaryContentId={}", binaryContentId);
        return binaryContentId;
    }

    @Override
    public InputStream get(UUID binaryContentId) {
        return s3Client.getObject(GetObjectRequest.builder()
            .bucket(bucket).key(binaryContentId.toString()).build());
    }

    @Override
    public ResponseEntity<?> download(BinaryContentResponseDto binaryContentDto) {
        InputStream inputStream = get(binaryContentDto.id());
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(binaryContentDto.contentType()))
            .header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + binaryContentDto.fileName() + "\"")
            .body(new InputStreamResource(inputStream));
    }

    @Override
    public void delete(UUID binaryContentId) {
        s3Client.deleteObject(DeleteObjectRequest.builder()
            .bucket(bucket).key(binaryContentId.toString()).build());
        log.info("S3 삭제 완료: binaryContentId={}", binaryContentId);
    }
}
