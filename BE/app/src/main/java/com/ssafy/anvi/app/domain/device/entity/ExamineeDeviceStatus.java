package com.ssafy.anvi.app.domain.device.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "examinee_device_status")
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExamineeDeviceStatus {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "device_status_id")
    private Integer id;

    @Column(name = "device_id", nullable = false)
    private Integer deviceId;

    @CreatedDate
    @Column(name = "changed_at", nullable = false, updatable = false, columnDefinition = "TIMESTAMPTZ")
    private LocalDateTime changedAt;

    @Column(name = "code", nullable = false, columnDefinition = "CHAR(7)")
    @JdbcTypeCode(SqlTypes.CHAR)
    private String code;

    public static ExamineeDeviceStatus of(Integer deviceId, String code) {
        ExamineeDeviceStatus s = new ExamineeDeviceStatus();
        s.deviceId = deviceId;
        s.code = code;
        return s;
    }
}
