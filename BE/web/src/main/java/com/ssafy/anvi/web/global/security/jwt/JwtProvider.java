package com.ssafy.anvi.web.global.security.jwt;

import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtProvider {

    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_REFRESH = "refresh";

    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_VERSION = "ver";
    private static final String CLAIM_TYPE = "type";

    private final JwtProperties jwtProperties;
    private final Key signingKey;

    public record ParsedToken(TokenStatus status, Claims claims) {
    }

    public JwtProvider(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
        this.signingKey = Keys.hmacShaKeyFor(jwtProperties.secret().getBytes(StandardCharsets.UTF_8));
    }

    public String createAccessToken(Integer userId, String role, long version) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + jwtProperties.accessTokenExpiration());

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(String.valueOf(userId))
                .claim(CLAIM_TYPE, TYPE_ACCESS)
                .claim(CLAIM_ROLE, role)
                .claim(CLAIM_VERSION, version)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    /**
     * Refresh token에 jti(JWT ID) claim 을 부여해 매 호출마다 JWT 문자열이 유일해지도록 보장한다.
     *
     * <p>jti 없이 subject/type/iat/exp 만으로 생성하면 iat/exp가 초 단위 정밀도라
     * 동일 userId 기준 1초 이내 연속 호출 시 bitwise 동일한 JWT가 생성된다.
     * 그 경우 rotation 이후 Redis 값이 변하지 않아 재사용 감지(AUTH-013)가 발화하지 않는다.
     * UUID 기반 jti를 매번 부여해 이 함정을 원천 차단한다.</p>
     */
    public String createRefreshToken(Integer userId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + jwtProperties.refreshTokenExpiration());

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(String.valueOf(userId))
                .claim(CLAIM_TYPE, TYPE_REFRESH)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    public Integer getUserIdFromToken(String token) {
        return Integer.valueOf(getClaims(token).getSubject());
    }

    public Integer getUserId(Claims claims) {
        return Integer.valueOf(claims.getSubject());
    }

    /**
     * Access token의 ver claim 추출. claim 미존재 시 0L (구버전 토큰 호환).
     */
    public long getVersionFromToken(String token) {
        Object v = getClaims(token).get(CLAIM_VERSION);
        if (v == null) {
            return 0L;
        }
        return ((Number) v).longValue();
    }

    public long getVersion(Claims claims) {
        Object v = claims.get(CLAIM_VERSION);
        if (v == null) {
            return 0L;
        }
        return ((Number) v).longValue();
    }

    /**
     * 토큰의 type claim 추출. claim 미존재 시 빈 문자열 반환(구버전 호환).
     */
    public String getTokenType(String token) {
        Object t = getClaims(token).get(CLAIM_TYPE);
        return t == null ? "" : t.toString();
    }

    public String getTokenType(Claims claims) {
        Object t = claims.get(CLAIM_TYPE);
        return t == null ? "" : t.toString();
    }

    /**
     * 토큰을 파싱하여 상태를 반환. 만료/위조를 구분해 호출자가 적절한 에러를 던지도록 한다.
     * 토큰 자체가 null/빈 문자열이면 INVALID.
     */
    public TokenStatus parse(String token) {
        return parseClaims(token).status();
    }

    public ParsedToken parseClaims(String token) {
        if (token == null || token.isBlank()) {
            return new ParsedToken(TokenStatus.INVALID, null);
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith((SecretKey) signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return new ParsedToken(TokenStatus.VALID, claims);
        } catch (ExpiredJwtException e) {
            return new ParsedToken(TokenStatus.EXPIRED, null);
        } catch (JwtException | IllegalArgumentException e) {
            return new ParsedToken(TokenStatus.INVALID, null);
        }
    }

    /**
     * 기존 호출 호환용. 신규 코드는 {@link #parse(String)}를 사용해 만료/위조를 구분할 것.
     */
    public boolean validateToken(String token) {
        return parse(token) == TokenStatus.VALID;
    }

    public Authentication getAuthentication(String token) {
        Claims claims = getClaims(token);

        return getAuthentication(claims);
    }

    public Authentication getAuthentication(Claims claims) {
        
        Integer userId = Integer.valueOf(claims.getSubject());
        String role = claims.get(CLAIM_ROLE, String.class);

        CustomUserPrincipal principal = new CustomUserPrincipal(userId, role);

        return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    }

    private Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith((SecretKey) signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
