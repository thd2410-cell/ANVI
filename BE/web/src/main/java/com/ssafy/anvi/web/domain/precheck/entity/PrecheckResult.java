package com.ssafy.anvi.web.domain.precheck.entity;

import com.ssafy.anvi.web.domain.device.entity.ExamineeDevice;
import com.ssafy.anvi.web.global.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * 응시자 사전 점검 결과.
 * App Server가 INSERT 책임. Web Server는 read-only.
 */
@Entity
@Table(name = "precheck_result")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PrecheckResult extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "precheck_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "device_id", nullable = false)
    private ExamineeDevice device;

    @Column(name = "device_status", columnDefinition = "JSONB")
    @JdbcTypeCode(SqlTypes.JSON)
    private String deviceStatus;

    @Column(name = "battery_optimization_off", nullable = false)
    private Boolean batteryOptimizationOff;

    @Column(name = "identity_verified", nullable = false)
    private Boolean identityVerified;

    @Column(name = "environment_verified", nullable = false)
    private Boolean environmentVerified;

    @Column(name = "camera_position_verified", nullable = false)
    private Boolean cameraPositionVerified;

    /**
     * 4개 점검 항목 모두 통과 여부.
     * - true: 모든 항목 통과
     * - false: 1개 이상 미통과 또는 null 필드 존재
     */
    public boolean allPassed() {
        return Boolean.TRUE.equals(batteryOptimizationOff)
                && Boolean.TRUE.equals(identityVerified)
                && Boolean.TRUE.equals(environmentVerified)
                && Boolean.TRUE.equals(cameraPositionVerified);
    }

    /**
     * 테스트 fixture 용 builder. App Server가 실제 INSERT를 담당하므로 Web 측 운영 코드에서 사용 X.
     */
    @Builder
    protected PrecheckResult(
            ExamineeDevice device,
            String deviceStatus,
            Boolean batteryOptimizationOff,
            Boolean identityVerified,
            Boolean environmentVerified,
            Boolean cameraPositionVerified
    ) {
        this.device = device;
        this.deviceStatus = deviceStatus;
        this.batteryOptimizationOff = batteryOptimizationOff;
        this.identityVerified = identityVerified;
        this.environmentVerified = environmentVerified;
        this.cameraPositionVerified = cameraPositionVerified;
    }
}
