package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.binaryContent.application.BinaryContentService;
import com.sprint.mission.discodeit.binaryContent.domain.BinaryContent;
import com.sprint.mission.discodeit.binaryContent.domain.BinaryContentStatus;
import com.sprint.mission.discodeit.binaryContent.dto.BinaryContentCreateRequestDto;
import com.sprint.mission.discodeit.binaryContent.dto.BinaryContentDto;
import com.sprint.mission.discodeit.binaryContent.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.binaryContent.storage.BinaryContentStorage;
import com.sprint.mission.discodeit.user.application.UserService;
import com.sprint.mission.discodeit.user.dto.UserCreateRequestDto;
import com.sprint.mission.discodeit.user.dto.UserDto;
import com.sprint.mission.discodeit.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

/**
 * 파일 업로드 이벤트 통합 테스트.
 * 리스너는 "트랜잭션이 커밋된 뒤"에만 실행되므로, 다른 통합 테스트와 달리 @Transactional(롤백)을 붙이지 않고
 * 실제로 커밋시킨 다음 DB에 남은 상태를 확인한다. 만든 데이터는 테스트가 끝날 때 직접 지운다.
 * 저장소(BinaryContentStorage)는 가짜로 바꿔 성공/실패를 마음대로 만든다.
 */
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("파일 업로드 이벤트 통합 테스트")
class BinaryContentEventIntegrationTest {

    @Autowired
    private BinaryContentService binaryContentService;
    @Autowired
    private UserService userService;
    @Autowired
    private BinaryContentRepository binaryContentRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoBean
    private BinaryContentStorage binaryContentStorage;

    private final List<UUID> createdUserIds = new ArrayList<>();
    private final List<UUID> createdBinaryContentIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        createdUserIds.stream().filter(userRepository::existsById).forEach(userRepository::deleteById);
        createdBinaryContentIds.stream().filter(binaryContentRepository::existsById)
                .forEach(binaryContentRepository::deleteById);
    }

    private MockMultipartFile file(byte[] bytes) {
        return new MockMultipartFile("data", "a.png", "image/png", bytes);
    }

    private BinaryContentStatus statusInDb(UUID id) {
        return binaryContentRepository.findById(id).map(BinaryContent::getStatus).orElseThrow();
    }

    @Test
    @DisplayName("성공 - 커밋 후 리스너가 바이너리 데이터를 저장하고 상태가 SUCCESS로 DB에 반영된다")
    void create_success() {
        byte[] bytes = {1, 2, 3};

        BinaryContentDto dto = binaryContentService.create(new BinaryContentCreateRequestDto(file(bytes)));
        createdBinaryContentIds.add(dto.id());

        then(binaryContentStorage).should().put(dto.id(), bytes);
        assertThat(statusInDb(dto.id())).isEqualTo(BinaryContentStatus.SUCCESS);
    }

    @Test
    @DisplayName("실패 - 저장소에서 예외가 나면 상태가 FAIL로 DB에 반영되고, 메타데이터와 API 응답은 그대로 남는다")
    void create_storageFails() {
        given(binaryContentStorage.put(any(), any())).willThrow(new RuntimeException("S3 연결 실패"));

        BinaryContentDto dto = binaryContentService.create(new BinaryContentCreateRequestDto(file(new byte[]{1})));
        createdBinaryContentIds.add(dto.id());

        assertThat(dto.fileName()).isEqualTo("a.png");
        assertThat(statusInDb(dto.id())).isEqualTo(BinaryContentStatus.FAIL);
    }

    @Test
    @DisplayName("시점 - 리스너가 실행되는 순간 메타데이터는 이미 커밋되어 다른 트랜잭션에서도 보인다")
    void listener_runsAfterCommit() {
        TransactionTemplate newTransaction = new TransactionTemplate(transactionManager);
        newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        AtomicBoolean visibleFromOtherTransaction = new AtomicBoolean(false);

        given(binaryContentStorage.put(any(), any())).willAnswer(invocation -> {
            UUID id = invocation.getArgument(0);
            // 커밋 전이라면 별도 트랜잭션에서는 이 행이 보이지 않는다
            visibleFromOtherTransaction.set(
                    Boolean.TRUE.equals(newTransaction.execute(status -> binaryContentRepository.existsById(id))));
            return id;
        });

        BinaryContentDto dto = binaryContentService.create(new BinaryContentCreateRequestDto(file(new byte[]{1})));
        createdBinaryContentIds.add(dto.id());

        assertThat(visibleFromOtherTransaction).isTrue();
    }

    @Test
    @DisplayName("롤백 - 메타데이터 트랜잭션이 롤백되면 바이너리 데이터를 저장하지 않는다")
    void rollback_doesNotStore() {
        TransactionTemplate outer = new TransactionTemplate(transactionManager);
        List<UUID> ids = new ArrayList<>();

        outer.executeWithoutResult(status -> {
            ids.add(binaryContentService.create(new BinaryContentCreateRequestDto(file(new byte[]{1}))).id());
            status.setRollbackOnly();
        });

        then(binaryContentStorage).should(never()).put(any(), any());
        assertThat(binaryContentRepository.existsById(ids.get(0))).isFalse();
    }

    @Test
    @DisplayName("사용자 생성 - 프로필 이미지도 커밋 후 저장되고 상태가 SUCCESS가 된다")
    void userCreate_withProfile() {
        String username = "event-" + UUID.randomUUID().toString().substring(0, 8);
        byte[] bytes = {9, 8, 7};

        UserDto user = userService.create(
                new UserCreateRequestDto(username, username + "@test.com", "password1234"),
                new MockMultipartFile("profile", "profile.png", "image/png", bytes));
        createdUserIds.add(user.id());
        createdBinaryContentIds.add(user.profile().id());

        then(binaryContentStorage).should().put(eq(user.profile().id()), eq(bytes));
        assertThat(statusInDb(user.profile().id())).isEqualTo(BinaryContentStatus.SUCCESS);
    }
}
