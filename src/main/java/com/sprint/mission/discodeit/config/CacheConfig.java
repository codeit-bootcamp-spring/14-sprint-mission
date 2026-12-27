package com.sprint.mission.discodeit.config;

import com.github.benmanes.caffeine.cache.CaffeineSpec;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.cache.transaction.TransactionAwareCacheManagerProxy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager caffeineCacheManager =
            new CaffeineCacheManager("users", "userChannels", "userNotifications");
        caffeineCacheManager.setCaffeineSpec(
            CaffeineSpec.parse("maximumSize=100,expireAfterWrite=600s,recordStats"));

        // Caffeine 캐시 매니저를 감싸서, 트랜잭션 안의 evict/put을 커밋 후로 미룸
        return new TransactionAwareCacheManagerProxy(caffeineCacheManager);
    }
}