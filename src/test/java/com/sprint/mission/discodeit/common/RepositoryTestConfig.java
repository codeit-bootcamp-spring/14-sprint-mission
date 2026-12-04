package com.sprint.mission.discodeit.common;

import com.sprint.mission.discodeit.auth.security.jwt.JwtRegistry;
import com.sprint.mission.discodeit.binaryContent.mapper.BinaryContentMapperImpl;
import com.sprint.mission.discodeit.channel.mapper.ChannelMapperImpl;
import com.sprint.mission.discodeit.common.config.QuerydslConfig;
import com.sprint.mission.discodeit.user.mapper.UserMapperImpl;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/**
 * @DataJpaTest는 모든 Repository를 띄우는데, ChannelRepositoryImpl(QueryDSL)이
 * JPAQueryFactory와 ChannelMapper를 필요로 해서 슬라이스에 직접 등록한다.
 * UserMapper가 온라인 여부를 JwtRegistry로 판단하므로 "아무도 로그인하지 않은" 가짜 레지스트리도 함께 등록한다.
 */
@TestConfiguration
@Import({QuerydslConfig.class, ChannelMapperImpl.class, UserMapperImpl.class, BinaryContentMapperImpl.class})
public class RepositoryTestConfig {

    @Bean
    JwtRegistry jwtRegistry() {
        // 모든 hasActive* 메서드가 false를 반환한다
        return Mockito.mock(JwtRegistry.class);
    }
}
