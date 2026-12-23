package com.sprint.mission.discodeit.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.core.task.TaskExecutor;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;

import com.sprint.mission.discodeit.channel.application.ChannelService;
import com.sprint.mission.discodeit.channel.dto.ChannelDto;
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

/**
 * 진짜 Redis를 거치는 캐시 통합 테스트.
 * - localhost:6379에 Redis가 떠 있을 때만 실행되고, 꺼져 있으면 건너뛴다. (Docker가 꺼져 있어도 전체 테스트가 깨지지 않게)
 * - 개발용 앱의 캐시와 섞이지 않도록 Redis의 15번 DB를 따로 쓰고, 테스트가 끝나면 그 DB만 비운다.
 * - 다른 테스트는 Caffeine으로 "캐시 동작"을 확인하고, 이 테스트는 "Redis에 실제로 들어가고 나오는지"를 확인한다.
 */
@SpringBootTest(properties = {
    "spring.cache.type=redis",
    "spring.data.redis.database=15",
    "spring.jpa.properties.hibernate.generate_statistics=true"
})
@ActiveProfiles("test")
@WithMockUser(roles = "CHANNEL_MANAGER")
@EnabledIf("redisIsRunning")
@DisplayName("Redis 캐시 통합 테스트 (Redis가 떠 있을 때만 실행)")
class RedisCacheIntegrationTest {

    static boolean redisIsRunning() {
        String host = System.getenv().getOrDefault("REDIS_HOST", "localhost");
        int port = Integer.parseInt(System.getenv().getOrDefault("REDIS_PORT", "6379"));
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 500);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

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
    private StringRedisTemplate redis;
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
    void flushBefore() {
        flushTestDb();
    }

    @AfterEach
    void cleanUp() {
        AsyncTestUtils.awaitIdle(taskExecutor);
        notificationRepository.deleteAll();
        messageRepository.deleteAll();
        readStatusRepository.deleteAll();
        channelRepository.deleteAll();
        createdUserIds.stream().filter(userRepository::existsById).forEach(userRepository::deleteById);
        flushTestDb();
    }

    // ===== 도우미 =====

    /** 이 테스트가 쓰는 15번 DB만 비운다 (개발용 0번 DB는 건드리지 않는다) */
    private void flushTestDb() {
        redis.execute((org.springframework.data.redis.core.RedisCallback<Object>) connection -> {
            connection.serverCommands().flushDb();
            return null;
        });
    }

    private Set<String> redisKeys() {
        return redis.keys("*");
    }

    /**
     * Redis 캐시는 지우기(@CacheEvict)를 요청만 보내고 기다리지 않는다(비동기). 보통 몇 ms 안에 지워지므로 잠깐 기다렸다 확인한다.
     */
    private void awaitEvicted(Callable<Boolean> condition) {
        await().atMost(Duration.ofSeconds(2)).pollInterval(Duration.ofMillis(10)).until(condition);
    }

    /**
     * 쓰기 직후에는 비동기 지우기가 아직 진행 중일 수 있다. 캐시에 자리 잡을 때까지 조회를 반복해서,
     * "SQL을 한 번도 실행하지 않고 Redis에서 꺼낸 결과"를 돌려준다. 2초 안에 그런 조회가 없으면 실패한다.
     */
    private <T> T awaitCacheHit(Supplier<T> query) {
        AtomicReference<T> result = new AtomicReference<>();
        await().atMost(Duration.ofSeconds(2)).pollInterval(Duration.ofMillis(20)).until(() -> {
            long before = sqlCount();
            result.set(query.get());
            return sqlCount() == before;
        });
        return result.get();
    }

    private long sqlCount() {
        return entityManagerFactory.unwrap(SessionFactory.class).getStatistics().getPrepareStatementCount();
    }

    private UserDto createUser(String name) {
        String unique = name + "-" + UUID.randomUUID().toString().substring(0, 8);
        UserDto user = userService.create(new UserCreateRequestDto(unique, unique + "@test.com", "password1234"), null);
        createdUserIds.add(user.id());
        return user;
    }

    @Test
    @DisplayName("설정 - 캐시 매니저가 Redis이고, 키는 discodeit: 로 시작하며, 10분 뒤 만료된다")
    void storedInRedisWithPrefixAndTtl() {
        assertThat(cacheManager).isInstanceOf(RedisCacheManager.class);

        userService.findAll();

        String key = "discodeit:users::SimpleKey []";
        awaitEvicted(() -> redisKeys().contains(key));   // 저장도 비동기라 잠깐 기다린다
        assertThat(redisKeys()).containsExactly(key);
        Long ttlSeconds = redis.getExpire(key);
        assertThat(ttlSeconds).isBetween(1L, 600L);
        assertThat(redis.opsForValue().get(key)).contains("\"@class\":\"com.sprint.mission.discodeit.user.dto.UserDto\"");
    }

    @Test
    @DisplayName("사용자 목록 - 두 번째 조회는 SQL 없이 Redis에서 꺼내고, 내용이 첫 조회와 같다")
    void users_hitFromRedis() {
        createUser("kim");

        List<UserDto> first = userService.findAll();
        List<UserDto> second = awaitCacheHit(userService::findAll);
        assertThat(second).isEqualTo(first);
    }

    @Test
    @DisplayName("사용자 목록 - 사용자를 추가하면 Redis의 키가 지워지고, 새 사용자가 목록에 보인다")
    void users_evictedOnCreate() {
        userService.findAll();
        awaitEvicted(() -> redisKeys().contains("discodeit:users::SimpleKey []"));   // 저장도 비동기라 잠깐 기다린다

        UserDto lee = createUser("lee");

        awaitEvicted(() -> !redisKeys().contains("discodeit:users::SimpleKey []"));
        assertThat(userService.findAll()).extracting(UserDto::id).contains(lee.id());
    }

    @Test
    @DisplayName("채널 목록 - 사용자별 키로 저장되고, 참여자와 마지막 메시지 시각까지 그대로 복원되며, 채널을 추가하면 전부 지워진다")
    void channels_perUserKeyAndEvict() {
        UserDto kim = createUser("kim");
        UserDto lee = createUser("lee");
        ChannelDto dm = channelService.privateCreate(new PrivateChannelCreateRequest(List.of(kim.id(), lee.id())));
        messageService.create(new MessageCreateRequestDto(null, "안녕하세요", dm.id(), kim.id()), null);
        AsyncTestUtils.awaitIdle(taskExecutor);

        List<ChannelDto> first = channelService.findAllByUserId(kim.id());
        awaitCacheHit(() -> channelService.findAllByUserId(lee.id()));
        List<ChannelDto> second = awaitCacheHit(() -> channelService.findAllByUserId(kim.id()));
        assertThat(second).isEqualTo(first);
        assertThat(second.get(0).participants()).hasSize(2);
        assertThat(second.get(0).lastMessageAt()).isNotNull();
        assertThat(redisKeys()).contains("discodeit:channels::" + kim.id(), "discodeit:channels::" + lee.id());

        channelService.publicCreate(new PublicChannelCreateRequest("공지", "설명"));

        awaitEvicted(() -> redisKeys().stream().noneMatch(key -> key.startsWith("discodeit:channels::")));
        assertThat(channelService.findAllByUserId(kim.id())).hasSize(2);
    }

    @Test
    @DisplayName("알림 목록 - Redis에서 그대로 복원되고, 삭제하면 본인 키만 지워진다")
    void notifications_roundTripAndEvictOnlyRequester() {
        UserDto kim = createUser("kim");
        UserDto lee = createUser("lee");
        UserDto park = createUser("park");
        ChannelDto dm = channelService.privateCreate(
            new PrivateChannelCreateRequest(List.of(kim.id(), lee.id(), park.id())));
        messageService.create(new MessageCreateRequestDto(null, "안녕하세요", dm.id(), kim.id()), null);
        AsyncTestUtils.awaitIdle(taskExecutor);

        List<NotificationDto> first = notificationService.findAll(lee.id());
        awaitCacheHit(() -> notificationService.findAll(park.id()));
        List<NotificationDto> second = awaitCacheHit(() -> notificationService.findAll(lee.id()));
        assertThat(second).isEqualTo(first).hasSize(1);

        notificationService.delete(first.get(0).id(), lee.id());

        awaitEvicted(() -> !redisKeys().contains("discodeit:notifications::" + lee.id()));
        assertThat(redisKeys()).contains("discodeit:notifications::" + park.id());
        assertThat(notificationService.findAll(lee.id())).isEmpty();
    }
}
