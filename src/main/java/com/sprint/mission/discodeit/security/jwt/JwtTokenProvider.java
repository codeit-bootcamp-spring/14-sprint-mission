package com.sprint.mission.discodeit.security.jwt;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sprint.mission.discodeit.entity.Role;
import java.time.Duration;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.Date;
import java.util.UUID;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class JwtTokenProvider {

    private final JWSSigner signer;      // 서명용
    private final JWSVerifier verifier;  // 검증용
    private final long accessTokenExpirationMs;
    @Getter
    private final long refreshTokenExpirationMs;
    private final boolean cookieSecure;

    public JwtTokenProvider(
        @Value("${jwt.secret}") String secret,
        @Value("${jwt.access-token-expiration-ms}") long accessTokenExpirationMs,
        @Value("${jwt.refresh-token-expiration-ms}") long refreshTokenExpirationMs,
        @Value("${jwt.cookie-secure:true}") boolean cookieSecure) throws JOSEException {
        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.signer = new MACSigner(secretBytes);     // 32바이트 미만이면 여기서 예외
        this.verifier = new MACVerifier(secretBytes);
        this.accessTokenExpirationMs = accessTokenExpirationMs;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
        this.cookieSecure = cookieSecure;
    }

    // ===== 발급 =====
    public String generateAccessToken(UUID userId, String username, Role role) {
        Date now = new Date();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
            .jwtID(UUID.randomUUID().toString())
            .subject(userId.toString())
            .claim("username", username)
            .claim("role", role.name())
            .claim("type", "access")
            .issueTime(now)
            .expirationTime(new Date(now.getTime() + accessTokenExpirationMs))
            .build();
        return sign(claims);
    }

    public String generateRefreshToken(UUID userId) {
        Date now = new Date();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
            .jwtID(UUID.randomUUID().toString())
            .subject(userId.toString())
            .claim("type", "refresh")
            .issueTime(now)
            .expirationTime(new Date(now.getTime() + refreshTokenExpirationMs))
            .build();
        return sign(claims);
    }

    private String sign(JWTClaimsSet claims) {
        try {
            SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            jwt.sign(signer);
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("JWT 서명 실패", e);
        }
    }

    // ===== 검증 =====
    public TokenValidation validateToken(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!jwt.verify(verifier)) {
                return new TokenValidation(TokenStatus.INVALID, null);   // 위조
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            Date exp = claims.getExpirationTime();
            if (exp == null || exp.before(new Date())) {
                return new TokenValidation(TokenStatus.EXPIRED, null);   // 만료
            }
            return new TokenValidation(TokenStatus.VALID, claims);
        } catch (ParseException | JOSEException e) {
            return new TokenValidation(TokenStatus.INVALID, null);       // 형식 깨짐
        }
    }
    public static final String REFRESH_TOKEN_COOKIE = "REFRESH_TOKEN";

    public ResponseCookie createRefreshTokenCookie(String refreshToken) {
        return ResponseCookie.from(REFRESH_TOKEN_COOKIE, refreshToken)
            .httpOnly(true)
            .secure(cookieSecure)
            .sameSite("Strict")
            .path("/api/auth")
            .maxAge(Duration.ofMillis(refreshTokenExpirationMs))
            .build();
    }
    public ResponseCookie createExpiredRefreshTokenCookie() {
        return ResponseCookie.from(REFRESH_TOKEN_COOKIE, "")
            .httpOnly(true)
            .secure(cookieSecure)
            .sameSite("Strict")
            .path("/api/auth")   // 발급할 때랑 반드시 같아야 함
            .maxAge(0)           // 즉시 만료 → 브라우저가 삭제
            .build();
    }




}