package com.ssafy.anvi.app.global.security.jwt;

import com.ssafy.anvi.app.global.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
public class JwtProviderTest {

    @Mock private JwtProperties jwtProperties;
    @InjectMocks private JwtProvider jwtProvider;
    private static final String TEST_SECRET = "vq13QDwbuGWW0P+XCwQFkXyeDaanab4cdQvc41GdC2dTAcLZ428gDVNfbGSib5Ybua+dFwHYCUrsST2fN9UBAw==";

    @BeforeEach
    void setUp() {
        given(jwtProperties.getSecret()).willReturn(TEST_SECRET);
    }

    @Test
    void 토큰_생성_추출_테스트() {
        // given
        Integer examineeId = 1;
        Integer examId = 2;
        LocalDateTime scheduledEnd = LocalDateTime.now().plusHours(2);

        // when
        String token = jwtProvider.generateToken(examineeId, examId, scheduledEnd);

        // then
        assertThat(jwtProvider.getExamineeId(token)).isEqualTo(examineeId);
        assertThat(jwtProvider.getExamId(token)).isEqualTo(examId);
    }

    @Test
    void 만료_토큰_테스트() {
        // given
        Integer examineeId = 1;
        Integer examId = 2;
        LocalDateTime scheduledEnd = LocalDateTime.now().minusHours(2);
        String expiredToken = jwtProvider.generateToken(examineeId, examId, scheduledEnd);

        // when & then
        assertThatThrownBy(() -> jwtProvider.validateToken(expiredToken))
                .isInstanceOf(BusinessException.class);
    }
}
