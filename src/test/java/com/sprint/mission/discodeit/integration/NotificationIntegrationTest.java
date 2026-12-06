package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.auth.security.DiscodeitUserDetails;
import com.sprint.mission.discodeit.channel.domain.Channel;
import com.sprint.mission.discodeit.common.AsyncTestUtils;
import com.sprint.mission.discodeit.channel.domain.ChannelType;
import com.sprint.mission.discodeit.channel.repository.ChannelRepository;
import com.sprint.mission.discodeit.message.application.MessageService;
import com.sprint.mission.discodeit.message.dto.MessageCreateRequestDto;
import com.sprint.mission.discodeit.message.repository.MessageRepository;
import com.sprint.mission.discodeit.notification.domain.Notification;
import com.sprint.mission.discodeit.notification.repository.NotificationRepository;
import com.sprint.mission.discodeit.readStatus.domain.ReadStatus;
import com.sprint.mission.discodeit.readStatus.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.user.domain.Role;
import com.sprint.mission.discodeit.user.domain.User;
import com.sprint.mission.discodeit.user.dto.UserDto;
import com.sprint.mission.discodeit.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 알림 통합 테스트.
 * 알림은 "메시지 등록/권한 변경 트랜잭션이 커밋된 뒤" 리스너가 만들기 때문에,
 * 다른 통합 테스트와 달리 @Transactional(롤백)을 붙이지 않고 실제로 커밋시킨 다음 DB에 남은 알림을 확인한다.
 * 만든 데이터는 테스트가 끝날 때 직접 지운다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(MockMvcSecurityTestConfig.class)
@DisplayName("알림 통합 테스트")
class NotificationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private MessageService messageService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ChannelRepository channelRepository;
    @Autowired
    private ReadStatusRepository readStatusRepository;
    @Autowired
    private MessageRepository messageRepository;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private TaskExecutor taskExecutor;

    private final List<UUID> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        awaitAsync();
        notificationRepository.deleteAll();
        messageRepository.deleteAll();
        readStatusRepository.deleteAll();
        channelRepository.deleteAll();
        createdUserIds.stream().filter(userRepository::existsById).forEach(userRepository::deleteById);
    }

    // ===== 사전 데이터 =====

    /** 알림은 @Async 리스너가 만들기 때문에, 확인하기 전에 비동기 작업이 끝나길 기다린다 */
    private void awaitAsync() {
        AsyncTestUtils.awaitIdle(taskExecutor);
    }

    private User createUser(String name) {
        String unique = name + "-" + UUID.randomUUID().toString().substring(0, 8);
        User user = userRepository.save(User.create(unique, unique + "@test.com", "password1234"));
        createdUserIds.add(user.getId());
        return user;
    }

    private Channel createChannel(ChannelType type, String name) {
        return channelRepository.save(new Channel(type, name, null));
    }

    private ReadStatus join(User user, Channel channel) {
        return readStatusRepository.save(new ReadStatus(user, channel));
    }

    private void sendMessage(Channel channel, User author, String content) {
        messageService.create(new MessageCreateRequestDto(null, content, channel.getId(), author.getId()), null);
        awaitAsync();
    }

    private List<Notification> notificationsOf(User user) {
        return notificationRepository.findAllByReceiverIdOrderByCreatedAtDesc(user.getId());
    }

    private RequestPostProcessor loginAs(User user) {
        UserDto userDto = new UserDto(user.getId(), user.getUserName(), user.getEmail(), null, true, Role.USER);
        return user(new DiscodeitUserDetails(userDto, "password1234"));
    }

    @Nested
    @DisplayName("채널 알림 여부 (ReadStatus.notificationEnabled)")
    class NotificationEnabled {

        @Test
        @DisplayName("PRIVATE 채널은 true, PUBLIC 채널은 false로 초기화되어 DB에 저장된다")
        void defaultByChannelType() {
            User kim = createUser("kim");
            ReadStatus privateStatus = join(kim, createChannel(ChannelType.PRIVATE, null));
            ReadStatus publicStatus = join(kim, createChannel(ChannelType.PUBLIC, "공지"));

            assertThat(readStatusRepository.findById(privateStatus.getId()).orElseThrow().isNotificationEnabled()).isTrue();
            assertThat(readStatusRepository.findById(publicStatus.getId()).orElseThrow().isNotificationEnabled()).isFalse();
        }

        @Test
        @DisplayName("PATCH /api/readStatuses/{id} - 알림 여부만 보내도 수정되고 응답에 반영된다")
        void updateByApi() throws Exception {
            User kim = createUser("kim");
            ReadStatus status = join(kim, createChannel(ChannelType.PUBLIC, "공지"));

            mockMvc.perform(patch("/api/readStatuses/{id}", status.getId())
                            .with(loginAs(kim)).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"newNotificationEnabled": true}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.notificationEnabled").value(true));

            assertThat(readStatusRepository.findById(status.getId()).orElseThrow().isNotificationEnabled()).isTrue();
        }
    }

    @Nested
    @DisplayName("메시지 등록 알림 (MessageCreatedEvent)")
    class MessageCreated {

        @Test
        @DisplayName("PRIVATE 채널 - 보낸 사람을 뺀 참여자 모두에게 알림이 생성된다")
        void privateChannel_notifiesOthers() {
            User kim = createUser("kim");
            User lee = createUser("lee");
            User park = createUser("park");
            Channel channel = createChannel(ChannelType.PRIVATE, null);
            join(kim, channel);
            join(lee, channel);
            join(park, channel);

            sendMessage(channel, kim, "안녕하세요");

            assertThat(notificationsOf(kim)).isEmpty();
            assertThat(notificationsOf(lee)).hasSize(1);
            assertThat(notificationsOf(park)).hasSize(1);
            assertThat(notificationsOf(lee).get(0).getTitle()).startsWith(kim.getUserName() + " (#");
            assertThat(notificationsOf(lee).get(0).getContent()).isEqualTo("안녕하세요");
        }

        @Test
        @DisplayName("PUBLIC 채널 - 알림을 켠 사용자에게만 '보낸 사람 (#채널명)' 알림이 생성된다")
        void publicChannel_onlyEnabledUsers() {
            User kim = createUser("kim");
            User lee = createUser("lee");
            User park = createUser("park");
            Channel channel = createChannel(ChannelType.PUBLIC, "공지");
            join(kim, channel);
            ReadStatus leeStatus = join(lee, channel);
            join(park, channel);

            // 아무도 알림을 켜지 않았으면 알림이 없다
            sendMessage(channel, kim, "첫 번째");
            assertThat(notificationRepository.count()).isZero();

            // lee만 알림을 켠다
            leeStatus.updateNotificationEnabled(true);
            readStatusRepository.save(leeStatus);
            sendMessage(channel, kim, "두 번째");

            assertThat(notificationsOf(park)).isEmpty();
            assertThat(notificationsOf(kim)).isEmpty();
            assertThat(notificationsOf(lee)).hasSize(1);
            assertThat(notificationsOf(lee).get(0).getTitle()).isEqualTo(kim.getUserName() + " (#공지)");
            assertThat(notificationsOf(lee).get(0).getContent()).isEqualTo("두 번째");
        }

        @Test
        @DisplayName("다른 채널의 알림 설정은 영향을 주지 않는다")
        void otherChannel_notNotified() {
            User kim = createUser("kim");
            User lee = createUser("lee");
            Channel chat = createChannel(ChannelType.PRIVATE, null);
            Channel other = createChannel(ChannelType.PRIVATE, null);
            join(kim, chat);
            join(lee, other);

            sendMessage(chat, kim, "안녕하세요");

            assertThat(notificationsOf(lee)).isEmpty();
        }

        @Test
        @DisplayName("메시지 등록 트랜잭션이 롤백되면 알림을 만들지 않는다")
        void rollback_noNotification() {
            User kim = createUser("kim");
            User lee = createUser("lee");
            Channel channel = createChannel(ChannelType.PRIVATE, null);
            join(kim, channel);
            join(lee, channel);

            new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                sendMessage(channel, kim, "취소될 메시지");
                status.setRollbackOnly();
            });
            awaitAsync();

            assertThat(messageRepository.count()).isZero();
            assertThat(notificationsOf(lee)).isEmpty();
        }
    }

    @Nested
    @DisplayName("권한 변경 알림 (RoleUpdatedEvent)")
    class RoleUpdated {

        @Test
        @DisplayName("권한이 바뀐 당사자에게 '권한이 변경되었습니다.' / 'USER -> CHANNEL_MANAGER' 알림이 생성된다")
        void roleChange_notifiesTarget() throws Exception {
            User kim = createUser("kim");
            User lee = createUser("lee");

            mockMvc.perform(put("/api/auth/role")
                            .with(user("admin").roles("ADMIN")).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"userId": "%s", "newRole": "CHANNEL_MANAGER"}
                                    """.formatted(kim.getId())))
                    .andExpect(status().isOk());
            awaitAsync();

            assertThat(notificationsOf(lee)).isEmpty();
            assertThat(notificationsOf(kim)).hasSize(1);
            assertThat(notificationsOf(kim).get(0).getTitle()).isEqualTo("권한이 변경되었습니다.");
            assertThat(notificationsOf(kim).get(0).getContent()).isEqualTo("USER -> CHANNEL_MANAGER");
        }
    }

    @Nested
    @DisplayName("알림 API")
    class Api {

        private Notification notify(User receiver, String title) {
            return notificationRepository.save(new Notification(receiver.getId(), title, "내용"));
        }

        @Test
        @DisplayName("GET /api/notifications - 내 알림만 조회된다 (200)")
        void findAll_onlyMine() throws Exception {
            User kim = createUser("kim");
            User lee = createUser("lee");
            Notification mine = notify(kim, "내 알림");
            notify(lee, "남의 알림");

            mockMvc.perform(get("/api/notifications").with(loginAs(kim)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(mine.getId().toString()))
                    .andExpect(jsonPath("$[0].receiverId").value(kim.getId().toString()))
                    .andExpect(jsonPath("$[0].title").value("내 알림"))
                    .andExpect(jsonPath("$[0].content").value("내용"))
                    .andExpect(jsonPath("$[0].createdAt").exists());
        }

        @Test
        @DisplayName("GET /api/notifications - 인증하지 않으면 401")
        void findAll_unauthenticated() throws Exception {
            mockMvc.perform(get("/api/notifications").with(anonymous()))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("DELETE /api/notifications/{id} - 내 알림이면 204이고 삭제된다")
        void delete_mine() throws Exception {
            User kim = createUser("kim");
            Notification mine = notify(kim, "내 알림");

            mockMvc.perform(delete("/api/notifications/{id}", mine.getId()).with(loginAs(kim)).with(csrf()))
                    .andExpect(status().isNoContent());

            assertThat(notificationRepository.existsById(mine.getId())).isFalse();
        }

        @Test
        @DisplayName("DELETE /api/notifications/{id} - 남의 알림이면 403이고 삭제되지 않는다")
        void delete_others() throws Exception {
            User kim = createUser("kim");
            User lee = createUser("lee");
            Notification leeNotification = notify(lee, "남의 알림");

            mockMvc.perform(delete("/api/notifications/{id}", leeNotification.getId()).with(loginAs(kim)).with(csrf()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

            assertThat(notificationRepository.existsById(leeNotification.getId())).isTrue();
        }

        @Test
        @DisplayName("DELETE /api/notifications/{id} - 없는 알림이면 404")
        void delete_notFound() throws Exception {
            User kim = createUser("kim");

            mockMvc.perform(delete("/api/notifications/{id}", UUID.randomUUID()).with(loginAs(kim)).with(csrf()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("NOTIFICATION_NOT_FOUND"));
        }

        @Test
        @DisplayName("DELETE /api/notifications/{id} - 인증하지 않으면 401")
        void delete_unauthenticated() throws Exception {
            User kim = createUser("kim");
            Notification mine = notify(kim, "내 알림");

            mockMvc.perform(delete("/api/notifications/{id}", mine.getId()).with(anonymous()).with(csrf()))
                    .andExpect(status().isUnauthorized());

            assertThat(notificationRepository.existsById(mine.getId())).isTrue();
        }
    }
}
