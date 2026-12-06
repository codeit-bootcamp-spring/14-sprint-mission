package com.sprint.mission.discodeit.common;

import static org.awaitility.Awaitility.await;

import java.time.Duration;

import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 이벤트 리스너가 @Async로 다른 스레드에서 실행되므로,
 * 테스트에서 결과를 확인하기 전에 비동기 작업이 모두 끝날 때까지 기다린다.
 */
public final class AsyncTestUtils {

    private AsyncTestUtils() {
    }

    public static void awaitIdle(TaskExecutor taskExecutor) {
        if (!(taskExecutor instanceof ThreadPoolTaskExecutor executor)) {
            return;
        }
        await().pollDelay(Duration.ofMillis(100))
            // 재시도(1초 + 2초 + 4초 대기)까지 끝나길 기다려야 하므로 넉넉하게 잡는다
            .atMost(Duration.ofSeconds(30))
            .until(() -> executor.getActiveCount() == 0 && executor.getQueueSize() == 0);
    }
}
