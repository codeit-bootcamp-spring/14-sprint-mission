package com.sprint.mission.discodeit.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.cache.RedisCacheConfiguration;

import com.sprint.mission.discodeit.binaryContent.domain.BinaryContentStatus;
import com.sprint.mission.discodeit.binaryContent.dto.BinaryContentDto;
import com.sprint.mission.discodeit.channel.domain.ChannelType;
import com.sprint.mission.discodeit.channel.dto.ChannelDto;
import com.sprint.mission.discodeit.notification.dto.NotificationDto;
import com.sprint.mission.discodeit.user.domain.Role;
import com.sprint.mission.discodeit.user.dto.UserDto;

import tools.jackson.databind.json.JsonMapper;

/**
 * Redis 캐시 설정(직렬화) 테스트. Redis 서버 없이 실행된다.
 * Redis에는 자바 객체를 그대로 넣을 수 없어 JSON 글자로 바꿔 넣는다.
 * 캐시에 넣는 세 가지 목록(사용자/채널/알림)이 "JSON으로 바꿨다가 다시 꺼내도" 원래와 같은지 확인한다.
 * 허용 패키지(allowIfSubType)가 틀리면 꺼낼 때 예외가 나서 이 테스트가 실패한다.
 */
class RedisCacheConfigurationTest {

    private final RedisCacheConfiguration configuration =
        new CacheConfig().redisCacheConfiguration(JsonMapper.builder().build());

    private String toJson(Object value) {
        ByteBuffer bytes = configuration.getValueSerializationPair().write(value);
        return StandardCharsets.UTF_8.decode(bytes).toString();
    }

    private Object roundTrip(Object value) {
        ByteBuffer bytes = configuration.getValueSerializationPair().write(value);
        return configuration.getValueSerializationPair().read(bytes);
    }

    private UserDto user(String name) {
        return new UserDto(UUID.randomUUID(), name, name + "@test.com",
            new BinaryContentDto(UUID.randomUUID(), "a.png", 3L, "image/png", BinaryContentStatus.SUCCESS),
            true, Role.CHANNEL_MANAGER);
    }

    @Test
    @DisplayName("설정 - 키 앞에 discodeit: 가 붙고, 10분 뒤 만료되며, null은 저장하지 않는다")
    void settings() {
        assertThat(configuration.getKeyPrefixFor("users")).isEqualTo("discodeit:users::");
        assertThat(configuration.getTtlFunction().getTimeToLive("key", "value")).isEqualTo(Duration.ofSeconds(600));
        assertThat(configuration.getAllowCacheNullValues()).isFalse();
    }

    @Test
    @DisplayName("사용자 목록 - 프로필(파일 상태 포함), 권한, 접속 여부까지 그대로 복원된다")
    void users() {
        List<UserDto> users = Stream.of(
            user("kim"),
            new UserDto(UUID.randomUUID(), "lee", "lee@test.com", null, false, Role.USER)).toList();

        assertThat(roundTrip(users)).isEqualTo(users);
    }

    @Test
    @DisplayName("채널 목록 - 참여자 목록과 마지막 메시지 시각(Instant)까지 그대로 복원된다")
    void channels() {
        List<ChannelDto> channels = Stream.of(
            new ChannelDto(UUID.randomUUID(), ChannelType.PUBLIC, "공지", "설명", List.of(), null),
            new ChannelDto(UUID.randomUUID(), ChannelType.PRIVATE, null, null,
                List.of(user("kim"), user("lee")), Instant.now())).toList();

        assertThat(roundTrip(channels)).isEqualTo(channels);
    }

    @Test
    @DisplayName("알림 목록 - 그대로 복원된다")
    void notifications() {
        List<NotificationDto> notifications = Stream.of(
            new NotificationDto(UUID.randomUUID(), Instant.now(), UUID.randomUUID(), "제목", "내용")).toList();

        assertThat(roundTrip(notifications)).isEqualTo(notifications);
    }

    @Test
    @DisplayName("빈 목록도 그대로 복원된다")
    void emptyList() {
        assertThat(roundTrip(List.of())).isEqualTo(List.of());
    }

    @Test
    @DisplayName("저장되는 JSON에 클래스 이름(@class)이 함께 적힌다 (꺼낼 때 어떤 DTO인지 알기 위해)")
    void jsonContainsClassName() {
        String json = toJson(Stream.of(user("kim")).toList());

        assertThat(json).contains("\"@class\":\"com.sprint.mission.discodeit.user.dto.UserDto\"");
        assertThat(json).contains("\"username\":\"kim\"");
    }
}
