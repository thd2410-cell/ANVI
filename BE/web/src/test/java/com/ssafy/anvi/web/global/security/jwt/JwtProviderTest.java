package com.ssafy.anvi.web.global.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;

import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

class JwtProviderTest {

    private static final long ACCESS_TTL = 3_600_000L;
    private static final long REFRESH_TTL = 1_209_600_000L;
    private static final long DEFAULT_VERSION = 0L;

    private final JwtProperties jwtProperties = new JwtProperties(
            "your-very-long-secret-key-your-very-long-secret-key",
            ACCESS_TTL,
            REFRESH_TTL
    );

    private final JwtProvider jwtProvider = new JwtProvider(jwtProperties);

    @Test
    @DisplayName("정상적인 사용자 정보가 주어지면 Access Token을 생성한다.")
    void createAccessToken_Success() {
        // Given
        Integer userId = 1;
        String role = "ROLE_USER";

        // When
        String accessToken = jwtProvider.createAccessToken(userId, role, DEFAULT_VERSION);

        // Then
        assertThat(accessToken).isNotBlank();
        assertThat(jwtProvider.getTokenType(accessToken)).isEqualTo(JwtProvider.TYPE_ACCESS);
        assertThat(jwtProvider.getVersionFromToken(accessToken)).isEqualTo(DEFAULT_VERSION);
    }

    @Test
    @DisplayName("정상적으로 생성된 토큰은 parse 호출 시 VALID를 반환한다.")
    void parse_ValidToken() {
        // Given
        String accessToken = jwtProvider.createAccessToken(1, "ROLE_USER", DEFAULT_VERSION);

        // When
        TokenStatus status = jwtProvider.parse(accessToken);

        // Then
        assertThat(status).isEqualTo(TokenStatus.VALID);
        assertThat(jwtProvider.validateToken(accessToken)).isTrue();
    }

    @Test
    @DisplayName("변조된 토큰은 parse 호출 시 INVALID를 반환한다.")
    void parse_InvalidToken() {
        // Given
        String invalidToken = "invalid.token.value";

        // When
        TokenStatus status = jwtProvider.parse(invalidToken);

        // Then
        assertThat(status).isEqualTo(TokenStatus.INVALID);
        assertThat(jwtProvider.validateToken(invalidToken)).isFalse();
    }

    @Test
    @DisplayName("정상 토큰에서 Authentication을 추출할 수 있다.")
    void getAuthentication_Success() {
        // Given
        Integer userId = 1;
        String role = "ROLE_USER";
        String accessToken = jwtProvider.createAccessToken(userId, role, DEFAULT_VERSION);

        // When
        Authentication authentication = jwtProvider.getAuthentication(accessToken);

        // Then
        assertThat(authentication).isNotNull();
        assertThat(authentication.getPrincipal()).isInstanceOf(CustomUserPrincipal.class);

        CustomUserPrincipal principal = (CustomUserPrincipal) authentication.getPrincipal();

        assertThat(principal.getUserId()).isEqualTo(userId);
        assertThat(principal.getRole()).isEqualTo(role);
        assertThat(authentication.getAuthorities())
                .extracting("authority")
                .contains(role);
    }

    @Test
    @DisplayName("Refresh 토큰은 type=refresh claim을 갖는다.")
    void createRefreshToken_HasRefreshType() {
        // Given
        String refreshToken = jwtProvider.createRefreshToken(1);

        // When / Then
        assertThat(jwtProvider.getTokenType(refreshToken)).isEqualTo(JwtProvider.TYPE_REFRESH);
    }
}
