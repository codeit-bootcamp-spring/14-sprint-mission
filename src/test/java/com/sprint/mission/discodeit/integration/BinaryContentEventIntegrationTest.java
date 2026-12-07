package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.binaryContent.application.BinaryContentService;
import com.sprint.mission.discodeit.common.AsyncTestUtils;
import com.sprint.mission.discodeit.binaryContent.domain.BinaryContent;
import com.sprint.mission.discodeit.binaryContent.domain.BinaryContentStatus;
import com.sprint.mission.discodeit.binaryContent.dto.BinaryContentCreateRequestDto;
import com.sprint.mission.discodeit.binaryContent.dto.BinaryContentDto;
import com.sprint.mission.discodeit.binaryContent.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.binaryContent.storage.BinaryContentStorage;
import com.sprint.mission.discodeit.notification.domain.Notification;
import com.sprint.mission.discodeit.notification.repository.NotificationRepository;
import com.sprint.mission.discodeit.user.application.UserService;
import com.sprint.mission.discodeit.user.domain.Role;
import com.sprint.mission.discodeit.user.domain.User;
import com.sprint.mission.discodeit.user.dto.UserCreateRequestDto;
import com.sprint.mission.discodeit.user.dto.UserDto;
import com.sprint.mission.discodeit.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.MDC;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.core.task.TaskExecutor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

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
    private NotificationRepository notificationRepository;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private TaskExecutor taskExecutor;

    @MockitoBean
    private BinaryContentStorage binaryContentStorage;

    private final List<UUID> createdUserIds = new ArrayList<>();
    private final List<UUID> createdBinaryContentIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        awaitAsync();
        notificationRepository.deleteAll();
        createdUserIds.stream().filter(userRepository::existsById).forEach(userRepository::deleteById);
        createdBinaryContentIds.stream().filter(binaryContentRepository::existsById)
                .forEach(binaryContentRepository::deleteById);
    }

    private User createUser(Role role) {
        String unique = role.name().toLowerCase() + "-" + UUID.randomUUID().toString().substring(0, 8);
        User user = User.create(unique, unique + "@test.com", "password1234");
        user.updateRole(role);
        user = userRepository.save(user);
        createdUserIds.add(user.getId());
        return user;
    }

    private User createAdmin() {
        return createUser(Role.ADMIN);
    }

    private void awaitAsync() {
        AsyncTestUtils.awaitIdle(taskExecutor);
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
        awaitAsync();

        then(binaryContentStorage).should().put(dto.id(), bytes);
        assertThat(statusInDb(dto.id())).isEqualTo(BinaryContentStatus.SUCCESS);
    }

    @Test
    @DisplayName("응답 - 생성 직후 응답의 status는 PROCESSING이고, 업로드가 끝난 뒤 조회하면 SUCCESS다 (화면은 이 값이 SUCCESS일 때만 파일을 내려받는다)")
    void dto_containsStatus() {
        BinaryContentDto created = binaryContentService.create(new BinaryContentCreateRequestDto(file(new byte[]{1})));
        createdBinaryContentIds.add(created.id());

        assertThat(created.status()).isEqualTo(BinaryContentStatus.PROCESSING);

        awaitAsync();
        assertThat(binaryContentService.find(created.id()).status()).isEqualTo(BinaryContentStatus.SUCCESS);
    }

    @Test
    @DisplayName("실패 - 저장소가 계속 실패하면 처음 1번 + 재시도 3번(총 4번) 시도한 뒤 상태가 FAIL이 되고, 메타데이터와 API 응답은 그대로 남는다")
    void create_storageFails() {
        given(binaryContentStorage.put(any(), any())).willThrow(new RuntimeException("S3 연결 실패"));

        BinaryContentDto dto = binaryContentService.create(new BinaryContentCreateRequestDto(file(new byte[]{1})));
        createdBinaryContentIds.add(dto.id());
        awaitAsync();

        then(binaryContentStorage).should(times(4)).put(eq(dto.id()), any());
        assertThat(dto.fileName()).isEqualTo("a.png");
        assertThat(statusInDb(dto.id())).isEqualTo(BinaryContentStatus.FAIL);
    }

    @Test
    @DisplayName("재시도 - 두 번 실패하고 세 번째에 성공하면 상태가 SUCCESS가 되고, 관리자에게 알림을 보내지 않는다")
    void create_retryThenSuccess() {
        User admin = createAdmin();
        given(binaryContentStorage.put(any(), any()))
                .willThrow(new RuntimeException("일시적 오류"))
                .willThrow(new RuntimeException("일시적 오류"))
                .willAnswer(invocation -> invocation.getArgument(0));

        BinaryContentDto dto = binaryContentService.create(new BinaryContentCreateRequestDto(file(new byte[]{1})));
        createdBinaryContentIds.add(dto.id());
        awaitAsync();

        then(binaryContentStorage).should(times(3)).put(eq(dto.id()), any());
        assertThat(statusInDb(dto.id())).isEqualTo(BinaryContentStatus.SUCCESS);
        assertThat(notificationRepository.findAllByReceiverIdOrderByCreatedAtDesc(admin.getId())).isEmpty();
    }

    @Test
    @DisplayName("최종 실패 - 재시도가 모두 실패하면 관리자에게 작업 이름, Request ID, BinaryContentId, 실패 이유가 담긴 알림이 간다 (일반 사용자에게는 가지 않는다)")
    void create_allRetriesFail_notifiesAdmins() {
        User admin = createAdmin();
        User normalUser = createUser(Role.USER);
        given(binaryContentStorage.put(any(), any())).willThrow(new RuntimeException("S3 연결 실패"));

        MDC.put("requestId", "req-5678");
        BinaryContentDto dto;
        try {
            dto = binaryContentService.create(new BinaryContentCreateRequestDto(file(new byte[]{1})));
        } finally {
            MDC.clear();
        }
        createdBinaryContentIds.add(dto.id());
        awaitAsync();

        List<Notification> toAdmin = notificationRepository.findAllByReceiverIdOrderByCreatedAtDesc(admin.getId());
        assertThat(toAdmin).hasSize(1);
        assertThat(toAdmin.get(0).getTitle()).isEqualTo("S3 파일 업로드 실패");
        assertThat(toAdmin.get(0).getContent())
                .contains("RequestId: req-5678")
                .contains("BinaryContentId: " + dto.id())
                .contains("Error: S3 연결 실패");
        assertThat(notificationRepository.findAllByReceiverIdOrderByCreatedAtDesc(normalUser.getId())).isEmpty();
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
        awaitAsync();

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

        awaitAsync();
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
        awaitAsync();

        then(binaryContentStorage).should().put(eq(user.profile().id()), eq(bytes));
        assertThat(statusInDb(user.profile().id())).isEqualTo(BinaryContentStatus.SUCCESS);
    }

    @Test
    @DisplayName("비동기 - 저장이 느려도 create는 바로 끝나고(그 시점 상태는 PROCESSING), 리스너는 Request ID와 인증 정보를 가진 채 다른 스레드에서 실행된다")
    void listener_runsAsync() throws Exception {
        CountDownLatch storageMayFinish = new CountDownLatch(1);
        AtomicReference<String> listenerThread = new AtomicReference<>();
        AtomicReference<String> listenerRequestId = new AtomicReference<>();
        AtomicReference<String> listenerUsername = new AtomicReference<>();

        given(binaryContentStorage.put(any(), any())).willAnswer(invocation -> {
            listenerThread.set(Thread.currentThread().getName());
            listenerRequestId.set(MDC.get("requestId"));
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            listenerUsername.set(authentication == null ? null : authentication.getName());
            // 테스트가 풀어 줄 때까지 "느린 업로드"를 흉내 낸다 (동기라면 create가 여기서 2초간 막힌다)
            storageMayFinish.await(2, TimeUnit.SECONDS);
            return invocation.getArgument(0);
        });

        MDC.put("requestId", "req-1234");
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new TestingAuthenticationToken("kim", "password"));
        SecurityContextHolder.setContext(context);
        try {
            long startedAt = System.currentTimeMillis();
            BinaryContentDto dto = binaryContentService.create(new BinaryContentCreateRequestDto(file(new byte[]{1})));
            long elapsedMs = System.currentTimeMillis() - startedAt;
            createdBinaryContentIds.add(dto.id());

            // 업로드가 아직 안 끝났는데도 create는 이미 반환됐다
            assertThat(elapsedMs).isLessThan(1500);
            assertThat(statusInDb(dto.id())).isEqualTo(BinaryContentStatus.PROCESSING);

            storageMayFinish.countDown();
            awaitAsync();

            assertThat(statusInDb(dto.id())).isEqualTo(BinaryContentStatus.SUCCESS);
            assertThat(listenerThread.get()).startsWith("async-").isNotEqualTo(Thread.currentThread().getName());
            assertThat(listenerRequestId.get()).isEqualTo("req-1234");
            assertThat(listenerUsername.get()).isEqualTo("kim");
        } finally {
            storageMayFinish.countDown();
            MDC.clear();
            SecurityContextHolder.clearContext();
        }
    }
}
