package com.sprint.mission.discodeit.auth.security.jwt;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.Date;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sprint.mission.discodeit.auth.security.DiscodeitUserDetails;

@Component
public class JwtTokenProvider {

    private final JWSSigner singer;
    private final JWSVerifier verifier;
    private final long accessExpirationMs;
    private final long refreshExpirationMs;
    public static final String REFRESH_TOKEN_COOKIE_NAME = "REFRESH_TOKEN";

    public JwtTokenProvider(
        @Value("${discodeit.jwt.secret}") String secret,
        @Value("${discodeit.jwt.access-token-expiration-ms}") long accessExpirationMs,
        @Value("${discodeit.jwt.refresh-token-expiration-ms}") long refreshExpirationMs
    ) throws JOSEException {
        byte[] key = secret.getBytes(StandardCharsets.UTF_8);
        this.singer = new MACSigner(key);
        this.verifier = new MACVerifier(key);
        this.accessExpirationMs = accessExpirationMs;
        this.refreshExpirationMs = refreshExpirationMs;
    }

    public String generateAccessToken(DiscodeitUserDetails user) {
        return generate(user, "access", accessExpirationMs);
    }

    public String generateRefreshToken(DiscodeitUserDetails user) {
        return generate(user, "refresh", refreshExpirationMs);
    }

    private String generate(DiscodeitUserDetails user, String type, long expirationMs) {
        Date now = new Date();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
            .subject(user.getUsername())
            .claim("userId", user.getUserDto().id().toString())
            .claim("role", user.getUserDto().role().name())
            .claim("type", type)
            .jwtID(UUID.randomUUID().toString())
            .issueTime(now)
            .expirationTime(new Date(now.getTime() + expirationMs))
            .build();

        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        try {
            jwt.sign(singer);
        } catch (JOSEException e) {
            throw new IllegalStateException("JWT 서명 실패", e);
        }
        return jwt.serialize();
    }

    public boolean validate(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            return jwt.verify(verifier)
                && new Date().before(jwt.getJWTClaimsSet().getExpirationTime());
        } catch (JOSEException | ParseException e) {
            return false;
        }
    }

    public String getUsername(String token) {
        try {
            return SignedJWT.parse(token).getJWTClaimsSet().getSubject();
        } catch (ParseException e) {
            throw new IllegalArgumentException("잘못된 토큰", e);
        }
    }

    public boolean validateRefreshToken(String token) {
        try {
            return validate(token)
                && "refresh".equals(SignedJWT.parse(token).getJWTClaimsSet().getStringClaim("type"));
        } catch (ParseException e) {
            return false;
        }
    }

    public UUID getUserId(String token) {
        try {
            return UUID.fromString(SignedJWT.parse(token).getJWTClaimsSet().getStringClaim("userId"));
        } catch (ParseException e) {
            throw new IllegalArgumentException("잘못된 토큰", e);
        }
    }
}
