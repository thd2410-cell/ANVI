package com.ssafy.anvi.web.domain.device.type;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * DeviceStatusCode.tryFromDbCode 의 normalize 동작 검증.
 * CHAR(7) 컬럼 패딩 + null/blank/unknown 케이스를 enum 내부에서 일관 처리하는지 확인.
 */
class DeviceStatusCodeTest {

    @Test
    @DisplayName("정확한 dbCode 매칭 → enum 반환")
    void tryFromDbCode_ExactMatch() {
        assertThat(DeviceStatusCode.tryFromDbCode("DEV_DIS"))
                .contains(DeviceStatusCode.DISCONNECTED);
        assertThat(DeviceStatusCode.tryFromDbCode("DEV_CON"))
                .contains(DeviceStatusCode.CONNECTED);
    }

    @Test
    @DisplayName("CHAR(7) trailing space 패딩 → trim 후 매칭")
    void tryFromDbCode_TrimsTrailingSpace() {
        // CHAR(N) 컬럼은 JDBC 가 패딩 포함해 반환할 수 있음
        assertThat(DeviceStatusCode.tryFromDbCode("DEV_DIS "))
                .contains(DeviceStatusCode.DISCONNECTED);
        assertThat(DeviceStatusCode.tryFromDbCode("  DEV_CON  "))
                .contains(DeviceStatusCode.CONNECTED);
    }

    @Test
    @DisplayName("null / blank → empty")
    void tryFromDbCode_NullOrBlank_ReturnsEmpty() {
        assertThat(DeviceStatusCode.tryFromDbCode(null)).isEmpty();
        assertThat(DeviceStatusCode.tryFromDbCode("")).isEmpty();
        assertThat(DeviceStatusCode.tryFromDbCode("   ")).isEmpty();
    }

    @Test
    @DisplayName("알 수 없는 코드 → empty")
    void tryFromDbCode_Unknown_ReturnsEmpty() {
        assertThat(DeviceStatusCode.tryFromDbCode("UNKNOWN")).isEmpty();
        assertThat(DeviceStatusCode.tryFromDbCode("DEV_???")).isEmpty();
    }

    @Test
    @DisplayName("dbCode / responseValue getter 정상 동작")
    void getters() {
        assertThat(DeviceStatusCode.DISCONNECTED.getDbCode()).isEqualTo("DEV_DIS");
        assertThat(DeviceStatusCode.DISCONNECTED.getResponseValue()).isEqualTo("DISCONNECTED");
    }
}
