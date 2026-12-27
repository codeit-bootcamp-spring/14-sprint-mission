package com.sprint.mission.discodeit.storage;

import java.lang.reflect.Method;
import org.springframework.resilience.retry.MethodRetryPredicate;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.exception.SdkServiceException;

public class TransientS3FailurePredicate implements MethodRetryPredicate {

    @Override
    public boolean shouldRetry(Method method, Throwable throwable) {
        // 타임아웃, 연결 끊김 같은 네트워크 문제
        if (throwable instanceof SdkClientException) {
            return true;
        }
        // S3 서버 오류(5xx), 요청 과다(429)만 재시도. 403, 404 등은 바로 실패
        if (throwable instanceof SdkServiceException e) {
            return e.statusCode() >= 500 || e.statusCode() == 429;
        }
        return false;
    }
}