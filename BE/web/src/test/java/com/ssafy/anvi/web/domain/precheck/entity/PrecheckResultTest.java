package com.ssafy.anvi.web.domain.precheck.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * PrecheckResult.allPassed() 비즈니스 helper 검증.
 */
class PrecheckResultTest {

    @Test
    @DisplayName("4개 항목 모두 true → allPassed = true")
    void allPassed_AllTrue() {
        PrecheckResult p = PrecheckResult.builder()
                .batteryOptimizationOff(true)
                .identityVerified(true)
                .environmentVerified(true)
                .cameraPositionVerified(true)
                .build();
        assertThat(p.allPassed()).isTrue();
    }

    @Test
    @DisplayName("1개라도 false 면 allPassed = false")
    void allPassed_OneFalse() {
        PrecheckResult p = PrecheckResult.builder()
                .batteryOptimizationOff(true)
                .identityVerified(false)
                .environmentVerified(true)
                .cameraPositionVerified(true)
                .build();
        assertThat(p.allPassed()).isFalse();
    }

    @Test
    @DisplayName("필드가 null 인 경우 (방어) → allPassed = false")
    void allPassed_NullField() {
        PrecheckResult p = PrecheckResult.builder()
                .batteryOptimizationOff(true)
                .identityVerified(null)
                .environmentVerified(true)
                .cameraPositionVerified(true)
                .build();
        assertThat(p.allPassed()).isFalse();
    }
}
