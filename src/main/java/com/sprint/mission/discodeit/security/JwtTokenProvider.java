package com.sprint.mission.discodeit.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenProvider {

    public static final String REFRESH_TOKEN_COOKIE_NAME = "REFRESH_TOKEN";
    private static final String TYPE_CLAIM = "type";
    private static final String ACCESS_TYPE = "access";
    private static final String REFRESH_TYPE = "refresh";

    private final JWSSigner signer;
    private final JWSVerifier verifier;
    private final Duration accessTokenValidity;
    private final Duration refreshTokenValidity;

    public JwtTokenProvider(
        @Value("${discodeit.jwt.secret}") String secret,
        @Value("${discodeit.jwt.access-token-validity}") Duration accessTokenValidity,
        @Value("${discodeit.jwt.refresh-token-validity}") Duration refreshTokenValidity
    ) throws JOSEException {
        byte[] key = secret.getBytes(StandardCharsets.UTF_8);
        this.signer = new MACSigner(key);
        this.verifier = new MACVerifier(key);
        this.accessTokenValidity = accessTokenValidity;
        this.refreshTokenValidity = refreshTokenValidity;
    }

    public String createAccessToken(UUID userId) {
        return createToken(userId, ACCESS_TYPE, accessTokenValidity);
    }

    public String createRefreshToken(UUID userId) {
        return createToken(userId, REFRESH_TYPE, refreshTokenValidity);
    }

    public boolean isValidAccessToken(String token) {
        return isValid(token, ACCESS_TYPE);
    }

    public boolean isValidRefreshToken(String token) {
        return isValid(token, REFRESH_TYPE);
    }

    public UUID getUserId(String token) {
        try {
            return UUID.fromString(SignedJWT.parse(token).getJWTClaimsSet().getSubject());
        } catch (ParseException e) {
            throw new IllegalArgumentException("토큰을 읽을 수 없습니다.", e);
        }
    }

    public ResponseCookie createRefreshTokenCookie(String refreshToken) {
        return createCookie(refreshToken, refreshTokenValidity);
    }

    public ResponseCookie createExpiredRefreshTokenCookie() {
        return createCookie("", Duration.ZERO);
    }

    private ResponseCookie createCookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_TOKEN_COOKIE_NAME, value)
            .httpOnly(true)
            .sameSite("Lax")
            .path("/api/auth")
            .maxAge(maxAge)
            .build();
    }

    private String createToken(UUID userId, String type, Duration validity) {
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
            .subject(userId.toString())
            .jwtID(UUID.randomUUID().toString())
            .claim(TYPE_CLAIM, type)
            .issueTime(Date.from(now))
            .expirationTime(Date.from(now.plus(validity)))
            .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        try {
            jwt.sign(signer);
        } catch (JOSEException e) {
            throw new IllegalStateException("토큰 서명에 실패했습니다.", e);
        }
        return jwt.serialize();
    }

    private boolean isValid(String token, String type) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!jwt.verify(verifier)) {
                return false;
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            return type.equals(claims.getStringClaim(TYPE_CLAIM))
                && claims.getExpirationTime() != null
                && claims.getExpirationTime().after(new Date());
        } catch (ParseException | JOSEException e) {
            return false;
        }
    }
}
