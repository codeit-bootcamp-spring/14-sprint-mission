package com.sprint.mission.discodeit.adapter.in.web.common.security.jwt;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sprint.mission.discodeit.core.application.user.port.in.dto.response.UserResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.text.ParseException;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Objects;
import java.util.UUID;

@Component
public class JwtTokenProvider {

    private final byte[] signingKey;
    private final JWSAlgorithm algorithm;
    private final ObjectMapper objectMapper;

    public JwtTokenProvider(@Value("${auth.jwt.secret-key}") byte[] encodedSignKey, ObjectMapper objectMapper) {
        signingKey = Base64.getDecoder().decode(encodedSignKey);
        algorithm = JWSAlgorithm.HS256;
        this.objectMapper = objectMapper;
    }

    public String generateAccessToken(UserResult user) {
        return generateToken(user, 1800L);
    }

    public String generateRefreshToken(UserResult user) {
        return generateToken(user, 72000L);
    }

    private String generateToken(UserResult user, long secondsToAdd) {
        JWSHeader header = new JWSHeader
                .Builder(algorithm)
                .type(JOSEObjectType.JWT)
                .build();

        Instant now = Instant.now();
        JWTClaimsSet payload = new JWTClaimsSet.Builder()
                .claim("user", user)
                .jwtID(UUID.randomUUID().toString())
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(secondsToAdd)))
                .build();

        SignedJWT signedToken = makeSignedToken(header, payload);
        return signedToken.serialize();
    }

    private SignedJWT makeSignedToken(JWSHeader header, JWTClaimsSet payload) {
        try {
            MACSigner signer = new MACSigner(signingKey);
            SignedJWT signing = new SignedJWT(header, payload);
            signing.sign(signer);
            return signing;
        } catch (JOSEException e) {
            throw new InvalidJwtException("JWT Signature 검증 불가", e);
        }
    }

    public UserResult validate(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            validateHashAlgorithm(jwt);
            validateSignature(jwt, signingKey);

            JWTClaimsSet payload = jwt.getJWTClaimsSet();
            validatePeriod(payload);

            Object claim = jwt.getJWTClaimsSet().getClaim("user");
            return objectMapper.convertValue(claim, UserResult.class);

        } catch (ParseException exception) {
            throw new InvalidJwtException("유효하지 않은 JWT 형식", exception);
        }
    }

    private void validateHashAlgorithm(SignedJWT jwt) {
        if (!algorithm.equals(jwt.getHeader().getAlgorithm())) {
            throw new InvalidJwtException("잘못된 암호화 알고리즘");
        }
    }

    private void validateSignature(SignedJWT jwt, byte[] signingKey) {
        try {
            MACVerifier verifier = new MACVerifier(signingKey);
            if (!jwt.verify(verifier)) {
                throw new InvalidJwtException("유효하지 않은 JWT Signature");
            }
        } catch (JOSEException e) {
            throw new InvalidJwtException("JWT Signature 검증 불가", e);
        }
    }

    private void validatePeriod(JWTClaimsSet payload) {
        Date now = Date.from(Instant.now());
        Date expiration = payload.getExpirationTime();
        if (Objects.isNull(expiration) || expiration.before(now)) {
            throw new InvalidJwtException("JWT 기한 만료");
        }
    }

    boolean isExpired(String token) {
        try {
            validatePeriod(SignedJWT.parse(token).getJWTClaimsSet());
            return false;
        } catch (ParseException | InvalidJwtException exception) {
            return true;
        }
    }
}
