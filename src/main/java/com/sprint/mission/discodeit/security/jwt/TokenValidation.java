package com.sprint.mission.discodeit.security.jwt;

import com.nimbusds.jwt.JWTClaimsSet;
import com.sprint.mission.discodeit.entity.Role;
import java.util.UUID;

public record TokenValidation(TokenStatus status, JWTClaimsSet claims) {
    public boolean isValid()        { return status == TokenStatus.VALID; }
    public boolean isExpired()      { return status == TokenStatus.EXPIRED; }
    public boolean isAccessToken()  { return "access".equals(claims.getClaim("type")); }
    public boolean isRefreshToken() { return "refresh".equals(claims.getClaim("type")); }
    public UUID userId()            { return UUID.fromString(claims.getSubject()); }
    public Role role()              { return Role.valueOf((String) claims.getClaim("role")); }
    public String username()        { return (String) claims.getClaim("username"); }

}
