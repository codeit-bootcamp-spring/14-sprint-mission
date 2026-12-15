package com.sprint.mission.discodeit.security.jwt;

import java.util.UUID;

/**
 * 로그인한 사용자의 토큰 상태를 관리합니다.
 */
public interface JwtRegistry {

    // 로그인 성공 시 등록 (최대 동시 로그인 수를 넘으면 오래된 것부터 제거)
    void registerJwtInformation(JwtInformation jwtInformation);

    // 해당 사용자의 모든 로그인 정보 삭제 (강제 로그아웃)
    void invalidateJwtInformationByUserId(UUID userId);

    // 로그인 상태 판단
    boolean hasActiveJwtInformationByUserId(UUID userId);

    // 필터에서 엑세스 토큰이 아직 유효한 로그인인지 확인
    boolean hasActiveJwtInformationByAccessToken(String accessToken);

    // 토큰 재발급 시 리프레시 토큰이 아직 유효한 로그인인지 확인
    boolean hasActiveJwtInformationByRefreshToken(String refreshToken);

    // 토큰 재발급 시 기존 토큰을 새 토큰으로 교체 (Rotation)
    void rotateJwtInformation(String refreshToken, JwtInformation newJwtInformation);

    // 만료된 로긍니 정보 정리
    void clearExpiredJwtInformation();
}
