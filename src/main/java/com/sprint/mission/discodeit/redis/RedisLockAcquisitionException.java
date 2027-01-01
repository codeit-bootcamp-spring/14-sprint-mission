package com.sprint.mission.discodeit.redis;

public class RedisLockAcquisitionException extends RuntimeException {
    public RedisLockAcquisitionException(String key) {
        super("Redis 락 획득 실패: " + key);
    }
}
