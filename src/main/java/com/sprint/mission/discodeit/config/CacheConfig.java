package com.sprint.mission.discodeit.config;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import java.time.Duration;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

@Configuration
@EnableCaching
public class CacheConfig {

  @Bean
  public RedisCacheConfiguration redisCacheConfiguration(ObjectMapper objectMapper) {
    var validator = BasicPolymorphicTypeValidator.builder()
        .allowIfSubType("com.sprint.mission.discodeit.dto.data.")
        .allowIfSubType("java.util.")
        .allowIfSubType("java.time.")
        .allowIfSubType(Enum.class)
        .build();
    var serializer = GenericJacksonJsonRedisSerializer.builder(objectMapper::rebuild)
        .enableDefaultTyping(validator)
        // Cache values are declared as Object, including final immutable lists and records.
        .writer((mapper, value) -> mapper.writerFor(Object.class).writeValueAsBytes(value))
        .build();

    return RedisCacheConfiguration.defaultCacheConfig()
        .serializeValuesWith(
            RedisSerializationContext.SerializationPair.fromSerializer(
                serializer
            )
        )
        .prefixCacheNameWith("discodeit:")
        .entryTtl(Duration.ofSeconds(600))
        .disableCachingNullValues();
  }
}
