package com.sprint.mission.discodeit.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.aop.Advisor;
import org.springframework.aop.framework.Advised;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.interceptor.CacheInterceptor;
import org.springframework.cache.interceptor.SimpleKey;
import org.springframework.context.annotation.Import;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.interceptor.TransactionInterceptor;

import com.sprint.mission.discodeit.auth.security.jwt.JwtRegistry;
import com.sprint.mission.discodeit.channel.application.ChannelService;
import com.sprint.mission.discodeit.channel.dto.ChannelDto;
import com.sprint.mission.discodeit.channel.dto.ChannelUpdateRequestDto;
import com.sprint.mission.discodeit.channel.dto.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.channel.dto.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.channel.repository.ChannelRepository;
import com.sprint.mission.discodeit.common.AsyncTestUtils;
import com.sprint.mission.discodeit.message.application.MessageService;
import com.sprint.mission.discodeit.message.dto.MessageCreateRequestDto;
import com.sprint.mission.discodeit.message.repository.MessageRepository;
import com.sprint.mission.discodeit.notification.dto.NotificationDto;
import com.sprint.mission.discodeit.notification.repository.NotificationRepository;
import com.sprint.mission.discodeit.notification.service.NotificationService;
import com.sprint.mission.discodeit.readStatus.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.user.application.UserService;
import com.sprint.mission.discodeit.user.dto.UserCreateRequestDto;
import com.sprint.mission.discodeit.user.dto.UserDto;
import com.sprint.mission.discodeit.user.repository.UserRepository;

import jakarta.persistence.EntityManagerFactory;
import jakarta.servlet.http.Cookie;

/**
 * 캐시 통합 테스트.
 * "두 번째 조회는 DB에 가지 않는다"를 확인하려고 Hibernate 통계(실행한 SQL 개수)를 켠다.
 * 캐시는 트랜잭션 롤백과 무관하게 남기 때문에 @Transactional(롤백) 없이 실제로 커밋하고, 만든 데이터와 캐시는 직접 지운다.
 * 퍼블릭 채널 생성/수정/삭제에 CHANNEL_MANAGER 권한이 필요해서 그 권한의 가짜 사용자로 실행한다.
 */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(MockMvcSecurityTestConfig.class)
@WithMockUser(roles = "CHANNEL_MANAGER")
@DisplayName("캐시 통합 테스트")
class CacheIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserService userService;
    @Autowired
    private ChannelService channelService;
    @Autowired
    private MessageService messageService;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private CacheManager cacheManager;
    @Autowired
    private JwtRegistry jwtRegistry;
    @Autowired
    private EntityManagerFactory entityManagerFactory;
    @Autowired
    private TaskExecutor taskExecutor;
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

    private final List<UUID> createdUserIds = new ArrayList<>();

    @BeforeEach
    void clearCachesBefore() {
        clearCaches();
    }

    @AfterEach
    void cleanUp() {
        awaitAsync();
        notificationRepository.deleteAll();
        messageRepository.deleteAll();
        readStatusRepository.deleteAll();
        channelRepository.deleteAll();
        createdUserIds.forEach(jwtRegistry::invalidateJwtInformationByUserId);
        createdUserIds.stream().filter(userRepository::existsById).forEach(userRepository::deleteById);
        clearCaches();
    }

    // ===== 도우미 =====

    private void clearCaches() {
        cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
    }

    private void awaitAsync() {
        AsyncTestUtils.awaitIdle(taskExecutor);
    }

    /** 지금까지 DB에 보낸 SQL 개수 */
    private long sqlCount() {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        return statistics.getPrepareStatementCount();
    }

    private Cache cache(String name) {
        return cacheManager.getCache(name);
    }

    private UserDto createUser(String name) {
        String unique = name + "-" + UUID.randomUUID().toString().substring(0, 8);
        UserDto user = userService.create(new UserCreateRequestDto(unique, unique + "@test.com", "password1234"), null);
        createdUserIds.add(user.id());
        return user;
    }

    private UserDto inUserList(UUID userId) {
        return userService.findAll().stream().filter(u -> u.id().equals(userId)).findFirst().orElse(null);
    }

    private ChannelDto inChannelList(UUID userId, UUID channelId) {
        return channelService.findAllByUserId(userId).stream()
            .filter(c -> c.id().equals(channelId)).findFirst().orElse(null);
    }

    private void sendMessage(UUID channelId, UUID authorId, String content) {
        messageService.create(new MessageCreateRequestDto(null, content, channelId, authorId), null);
        awaitAsync();
    }

    @Nested
    @DisplayName("설정")
    class Configuration {

        @Test
        @DisplayName("channels, notifications, users 세 캐시가 Caffeine으로 만들어진다")
        void cachesAreCaffeine() {
            assertThat(cacheManager.getCacheNames()).contains("channels", "notifications", "users");
            assertThat(cache("users").getNativeCache())
                .isInstanceOf(com.github.benmanes.caffeine.cache.Cache.class);
        }

        @Test
        @DisplayName("캐시 프록시가 트랜잭션 프록시보다 바깥에 있다 (적중 시 트랜잭션을 열지 않고, 비우기는 커밋 뒤에 실행된다)")
        void cacheAdviceWrapsTransactionAdvice() {
            List<Advisor> advisors = Arrays.asList(((Advised) channelService).getAdvisors());
            int cacheIndex = -1;
            int transactionIndex = -1;
            for (int i = 0; i < advisors.size(); i++) {
                if (advisors.get(i).getAdvice() instanceof CacheInterceptor) {
                    cacheIndex = i;
                }
                if (advisors.get(i).getAdvice() instanceof TransactionInterceptor) {
                    transactionIndex = i;
                }
            }

            assertThat(cacheIndex).isNotNegative();
            assertThat(transactionIndex).isNotNegative();
            // 앞에 있을수록 바깥쪽에서 감싼다
            assertThat(cacheIndex).isLessThan(transactionIndex);
        }
    }

    @Nested
    @DisplayName("사용자 목록 캐시 (users)")
    class Users {

        @Test
        @DisplayName("적중 - 첫 조회는 SQL을 실행하고, 두 번째 조회는 SQL을 한 번도 실행하지 않는다")
        void secondCallDoesNotHitDb() {
            createUser("kim");
            long before = sqlCount();

            List<UserDto> first = userService.findAll();
            long afterFirst = sqlCount();
            List<UserDto> second = userService.findAll();
            long afterSecond = sqlCount();

            assertThat(afterFirst).isGreaterThan(before);
            assertThat(afterSecond).isEqualTo(afterFirst);
            assertThat(second).isEqualTo(first);
            assertThat(cache("users").get(SimpleKey.EMPTY)).isNotNull();
        }

        @Test
        @DisplayName("무효화 - 사용자를 추가하면 캐시가 비워져 새 사용자가 목록에 보인다")
        void createEvicts() {
            userService.findAll();
            assertThat(cache("users").get(SimpleKey.EMPTY)).isNotNull();

            UserDto lee = createUser("lee");

            assertThat(cache("users").get(SimpleKey.EMPTY)).isNull();
            assertThat(inUserList(lee.id())).isNotNull();
        }

        @Test
        @DisplayName("무효화 - 로그인하면 접속 중으로, 로그아웃하면 접속 안 함으로 목록에 바로 반영된다")
        void loginAndLogoutEvict() throws Exception {
            UserDto kim = createUser("kim");
            assertThat(inUserList(kim.id()).online()).isFalse();

            MvcResult login = mockMvc.perform(post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .param("username", kim.username())
                    .param("password", "password1234")
                    .with(csrf()))
                .andExpect(status().isOk())
                .andReturn();
            assertThat(inUserList(kim.id()).online()).isTrue();

            Cookie refreshCookie = login.getResponse().getCookie("REFRESH_TOKEN");
            mockMvc.perform(post("/api/auth/logout").cookie(refreshCookie).with(csrf()))
                .andExpect(status().isNoContent());
            assertThat(inUserList(kim.id()).online()).isFalse();
        }
    }

    @Nested
    @DisplayName("사용자별 채널 목록 캐시 (channels)")
    class Channels {

        @Test
        @DisplayName("적중 - 같은 사용자의 두 번째 조회는 SQL을 실행하지 않고, 다른 사용자는 따로 저장된다")
        void cachedPerUser() {
            UserDto kim = createUser("kim");
            UserDto lee = createUser("lee");
            channelService.publicCreate(new PublicChannelCreateRequest("공지", "설명"));

            channelService.findAllByUserId(kim.id());
            long afterFirst = sqlCount();
            channelService.findAllByUserId(kim.id());
            long afterSecond = sqlCount();
            channelService.findAllByUserId(lee.id());
            long afterOtherUser = sqlCount();

            assertThat(afterSecond).isEqualTo(afterFirst);
            assertThat(afterOtherUser).isGreaterThan(afterSecond);
            assertThat(cache("channels").get(kim.id())).isNotNull();
            assertThat(cache("channels").get(lee.id())).isNotNull();
        }

        @Test
        @DisplayName("무효화 - 채널 추가/수정/삭제가 목록에 바로 반영된다")
        void createUpdateDeleteEvict() {
            UserDto kim = createUser("kim");
            assertThat(channelService.findAllByUserId(kim.id())).isEmpty();

            ChannelDto created = channelService.publicCreate(new PublicChannelCreateRequest("공지", "설명"));
            assertThat(inChannelList(kim.id(), created.id()).name()).isEqualTo("공지");

            channelService.update(created.id(), new ChannelUpdateRequestDto("새 공지", "새 설명"));
            assertThat(inChannelList(kim.id(), created.id()).name()).isEqualTo("새 공지");

            channelService.delete(created.id());
            assertThat(inChannelList(kim.id(), created.id())).isNull();
        }

        @Test
        @DisplayName("무효화 - 비공개 채널을 만들면 참여자의 목록에 바로 보인다")
        void privateCreateEvicts() {
            UserDto kim = createUser("kim");
            UserDto lee = createUser("lee");
            assertThat(channelService.findAllByUserId(lee.id())).isEmpty();

            ChannelDto created = channelService.privateCreate(
                new PrivateChannelCreateRequest(List.of(kim.id(), lee.id())));

            assertThat(inChannelList(lee.id(), created.id())).isNotNull();
        }

        @Test
        @DisplayName("무효화 - 메시지를 등록하면 채널 목록의 마지막 메시지 시각이 바로 반영된다")
        void messageCreateEvicts() {
            UserDto kim = createUser("kim");
            ChannelDto channel = channelService.publicCreate(new PublicChannelCreateRequest("공지", "설명"));
            assertThat(inChannelList(kim.id(), channel.id()).lastMessageAt()).isNull();

            sendMessage(channel.id(), kim.id(), "안녕하세요");

            assertThat(inChannelList(kim.id(), channel.id()).lastMessageAt()).isNotNull();
        }
    }

    @Nested
    @DisplayName("사용자별 알림 목록 캐시 (notifications)")
    class Notifications {

        @Test
        @DisplayName("적중 - 두 번째 조회는 SQL을 실행하지 않는다")
        void secondCallDoesNotHitDb() {
            UserDto lee = createUser("lee");

            notificationService.findAll(lee.id());
            long afterFirst = sqlCount();
            notificationService.findAll(lee.id());
            long afterSecond = sqlCount();

            assertThat(afterSecond).isEqualTo(afterFirst);
            assertThat(cache("notifications").get(lee.id())).isNotNull();
        }

        @Test
        @DisplayName("무효화 - 알림이 추가되면(메시지 등록) 받는 사람의 목록에 바로 보인다")
        void newNotificationEvicts() {
            UserDto kim = createUser("kim");
            UserDto lee = createUser("lee");
            ChannelDto channel = channelService.privateCreate(
                new PrivateChannelCreateRequest(List.of(kim.id(), lee.id())));
            assertThat(notificationService.findAll(lee.id())).isEmpty();

            sendMessage(channel.id(), kim.id(), "안녕하세요");

            assertThat(notificationService.findAll(lee.id()))
                .extracting(NotificationDto::content).containsExactly("안녕하세요");
        }

        @Test
        @DisplayName("무효화 - 알림을 삭제하면 본인 목록만 비워지고, 다른 사용자의 캐시는 그대로 남는다")
        void deleteEvictsOnlyRequester() {
            UserDto kim = createUser("kim");
            UserDto lee = createUser("lee");
            UserDto park = createUser("park");
            ChannelDto channel = channelService.privateCreate(
                new PrivateChannelCreateRequest(List.of(kim.id(), lee.id(), park.id())));
            sendMessage(channel.id(), kim.id(), "안녕하세요");
            List<NotificationDto> leeNotifications = notificationService.findAll(lee.id());
            assertThat(leeNotifications).hasSize(1);
            assertThat(notificationService.findAll(park.id())).hasSize(1);

            notificationService.delete(leeNotifications.get(0).id(), lee.id());

            assertThat(cache("notifications").get(lee.id())).isNull();
            assertThat(cache("notifications").get(park.id())).isNotNull();
            assertThat(notificationService.findAll(lee.id())).isEmpty();
        }
    }

    @Nested
    @DisplayName("Actuator 통계")
    class Actuator {

        @Test
        @DisplayName("GET /actuator/caches - 세 캐시가 목록에 나온다")
        void cachesEndpoint() throws Exception {
            mockMvc.perform(get("/actuator/caches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cacheManagers.cacheManager.caches.users").exists())
                .andExpect(jsonPath("$.cacheManagers.cacheManager.caches.channels").exists())
                .andExpect(jsonPath("$.cacheManagers.cacheManager.caches.notifications").exists());
        }

        @Test
        @DisplayName("GET /actuator/metrics/cache.gets - recordStats 덕분에 적중 횟수가 집계된다")
        void cacheGetsMetric() throws Exception {
            userService.findAll();   // miss
            userService.findAll();   // hit

            mockMvc.perform(get("/actuator/metrics/cache.gets")
                    .param("tag", "name:users")
                    .param("tag", "result:hit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.measurements[0].value").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1.0)));
        }
    }
}
