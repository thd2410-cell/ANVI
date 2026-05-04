package com.ssafy.anvi.app.domain.device.entity;

import com.ssafy.anvi.app.global.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;

@Entity
@Table(name = "precheck_result")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PrecheckResult extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "precheck_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id", nullable = false)
    private ExamineeDevice device;

    @Column(name = "device_status", columnDefinition = "JSONB")
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> deviceStatus;

    @Column(name = "battery_optimization_off", nullable = false)
    private Boolean batteryOptimizationOff = false;

    @Column(name = "identity_verified", nullable = false)
    private Boolean identityVerified = false;

    @Column(name = "environment_verified", nullable = false)
    private Boolean environmentVerified = false;

    @Column(name = "camera_position_verified", nullable = false)
    private Boolean cameraPositionVerified = false;

    public static PrecheckResult create(ExamineeDevice device) {
        PrecheckResult p = new PrecheckResult();
        p.device = device;
        return p;
    }

    public void updateBattery(Boolean batteryOptimizationOff, Map<String, Object> deviceStatus) {
        this.batteryOptimizationOff = batteryOptimizationOff;
        if (deviceStatus != null) this.deviceStatus = deviceStatus;
    }

    public void updateIdentity(Boolean identityVerified) {
        this.identityVerified = identityVerified;
    }

    public void updateEnvironment(Boolean environmentVerified) {
        this.environmentVerified = environmentVerified;
    }

    public void updateCamera(Boolean cameraPositionVerified) {
        this.cameraPositionVerified = cameraPositionVerified;
    }

    public boolean isAllPassed() {
        return Boolean.TRUE.equals(batteryOptimizationOff)
                && Boolean.TRUE.equals(identityVerified)
                && Boolean.TRUE.equals(environmentVerified)
                && Boolean.TRUE.equals(cameraPositionVerified);
    }
}
