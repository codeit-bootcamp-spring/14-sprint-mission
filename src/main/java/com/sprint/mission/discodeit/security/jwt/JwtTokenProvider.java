package com.sprint.mission.discodeit.security.jwt;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sprint.mission.discodeit.security.DiscodeitUserDetails;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.Date;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * JWT 발급, 유효성 검사, 정보 추출을 담당합니다.
 */
@Slf4j
@Component
public class JwtTokenProvider {

    public static final String REFRESH_TOKEN_COOKIE_NAME = "REFRESH_TOKEN";

    private static final String TOKEN_TYPE_CLAIM = "type";
    private static final String ACCESS_TOKEN_TYPE = "access";
    private static final String REFRESH_TOKEN_TYPE = "refresh";
    private static final String USER_ID_CLAIM = "userId";

    private final byte[] accessTokenSecret;
    private final long accessTokenExpirationMs;
    private final byte[] refreshTokenSecret;
    private final long refreshTokenExpirationMs;

    public JwtTokenProvider(
            @Value("${discodeit.jwt.access-token.secret}") String accessTokenSecret,
            @Value("${discodeit.jwt.access-token.expiration-ms}") long accessTokenExpirationMs,
            @Value("${discodeit.jwt.refresh-token.secret}") String refreshTokenSecret,
            @Value("${discodeit.jwt.refresh-token.expiration-ms}") long refreshTokenExpirationMs
    ) {
        // HS256 서명 키는 32바이트(256비트) 이상이어야 합니다.
        this.accessTokenSecret = accessTokenSecret.getBytes(StandardCharsets.UTF_8);
        this.accessTokenExpirationMs = accessTokenExpirationMs;
        this.refreshTokenSecret = refreshTokenSecret.getBytes(StandardCharsets.UTF_8);
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
    }

    // ===== 발급 =====

    public String generateAccessToken(DiscodeitUserDetails userDetails) {
        return generateToken(userDetails, ACCESS_TOKEN_TYPE, accessTokenSecret,
                accessTokenExpirationMs);
    }

    public String generateRefreshToken(DiscodeitUserDetails userDetails) {
        return generateToken(userDetails, REFRESH_TOKEN_TYPE, refreshTokenSecret,
                refreshTokenExpirationMs);
    }

    private String generateToken(DiscodeitUserDetails userDetails, String tokenType, byte[] secret,
                                 long expirationMs) {
        Date now = new Date();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(userDetails.getUsername())
                .claim(USER_ID_CLAIM, userDetails.getUserDto().id().toString())
                .claim(TOKEN_TYPE_CLAIM, tokenType)
                .jwtID(UUID.randomUUID().toString()) // 같은 시각에 발급해도 토큰이 겹치지 않게
                .issueTime(now)
                .expirationTime(new Date(now.getTime() + expirationMs))
                .build();

        try {
            JWSSigner signer = new MACSigner(secret);
            SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            signedJWT.sign(signer);
            return signedJWT.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("JWT 발급에 실패했습니다.", e);
        }
    }

    // ===== 유효성 검사 =====

    public boolean validateAccessToken(String token) {
        return validateToken(token, ACCESS_TOKEN_TYPE, accessTokenSecret);
    }

    public boolean validateRefreshToken(String token) {
        return validateToken(token, REFRESH_TOKEN_TYPE, refreshTokenSecret);
    }

    // 서명이 맞는지, 만료되지 않았는지, 토큰 종류(access/refresh)가 맞는지 확인합니다.
    private boolean validateToken(String token, String expectedType, byte[] secret) {
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            SignedJWT signedJWT = SignedJWT.parse(token);
            JWSVerifier verifier = new MACVerifier(secret);
            if (!signedJWT.verify(verifier)) {
                return false;
            }
            JWTClaimsSet claims = signedJWT.getJWTClaimsSet();
            Date expiration = claims.getExpirationTime();
            if (expiration == null || expiration.before(new Date())) {
                return false;
            }
            return expectedType.equals(claims.getStringClaim(TOKEN_TYPE_CLAIM));
        } catch (ParseException | JOSEException e) {
            log.debug("유효하지 않은 토큰: {}", e.getMessage());
            return false;
        }
    }

    // ===== 정보 추출 (유효성 검사를 통과한 토큰에만 사용) =====

    public String getUsernameFromToken(String token) {
        try {
            return SignedJWT.parse(token).getJWTClaimsSet().getSubject();
        } catch (ParseException e) {
            throw new IllegalArgumentException("토큰을 해석할 수 없습니다.", e);
        }
    }

    public UUID getUserIdFromToken(String token) {
        try {
            String userId = SignedJWT.parse(token).getJWTClaimsSet().getStringClaim(USER_ID_CLAIM);
            return UUID.fromString(userId);
        } catch (ParseException e) {
            throw new IllegalArgumentException("토큰을 해석할 수 없습니다.", e);
        }
    }

    // ===== 리프레시 토큰 쿠키 =====

    public Cookie generateRefreshTokenCookie(String refreshToken) {
        Cookie cookie = new Cookie(REFRESH_TOKEN_COOKIE_NAME, refreshToken);
        cookie.setHttpOnly(true); // 자바스크립트에서 읽을 수 없게 (XSS 대비)
        cookie.setPath("/");
        cookie.setMaxAge((int) (refreshTokenExpirationMs / 1000));
        return cookie;
    }

    public Cookie generateRefreshTokenExpirationCookie() {
        Cookie cookie = new Cookie(REFRESH_TOKEN_COOKIE_NAME, "");
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(0); // 0 이면 브라우저가 즉시 삭제
        return cookie;
    }
}