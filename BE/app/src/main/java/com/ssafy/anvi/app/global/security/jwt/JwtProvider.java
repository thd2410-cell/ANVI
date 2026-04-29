package com.ssafy.anvi.app.global.security.jwt;

import com.ssafy.anvi.app.global.exception.BusinessException;
import com.ssafy.anvi.app.global.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

@Component
@RequiredArgsConstructor
public class JwtProvider {
    private final JwtProperties properties;

    // 응시자 PIN 로그인 성공 시 JWT 발급
    public String generateToken(Integer examineeId, Integer examId, LocalDateTime scheduledEnd) {
        // 만료시간: 시험 종료 시간 + 30분
        Date expiration = toDate(scheduledEnd.plusMinutes(30));

        return Jwts.builder()
                .subject(String.valueOf(examineeId))
                .claim("examId", examId)
                .claim("role", "EXAMINEE")
                .expiration(expiration)
                .signWith(getSigningKey())
                .compact();
    }

    // 토큰 검증(서명 및 만료)
    public void validateToken(String token) {
        try {
            Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token);
        } catch(JwtException | IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.EXAMINEE_TOKEN_INVALID);
        }
    }

    // 클레임에서 응시자 ID 추출
    public Integer getExamineeId(String token) {
        return Integer.parseInt(getClaims(token).getSubject());
    }
    // 클레임에서 시험 ID 추출
    public Integer getExamId(String token) {
        return getClaims(token).get("examId", Integer.class);
    }


    /*************************************************************************
     * private helper method
     * ***********************************************************************/

    // Base64 디코딩된 secret을 이용해 HMAC-SHA256 서명 키를 생성
    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(properties.getSecret());
        return Keys.hmacShaKeyFor(keyBytes);
    }
    // LocalDateTime을 Date로 변환 (JJWT가 Date 사용)
    private Date toDate(LocalDateTime localDateTime) {
        return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
    }
    // 클레임 추출
    // 무조건 validateToken() 이후에 호출
    private Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
