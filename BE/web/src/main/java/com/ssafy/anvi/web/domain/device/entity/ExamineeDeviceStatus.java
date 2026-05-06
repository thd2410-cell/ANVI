package com.ssafy.anvi.web.domain.device.entity;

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

import java.sql.Types;
import java.time.LocalDateTime;

/**
 * 응시자 기기 상태 이력.
 * App Server가 상태 전이 시 INSERT, Web Server는 read-only.
 */
@Entity
@Table(name = "examinee_device_status")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExamineeDeviceStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "device_status_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id", nullable = false)
    private ExamineeDevice device;

    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt;

    @Column(name = "code", nullable = false, columnDefinition = "CHAR(7)")
    @JdbcTypeCode(Types.CHAR)
    private String code;

    /**
     * 테스트 fixture 용 builder.
     */
    @Builder
    protected ExamineeDeviceStatus(ExamineeDevice device, LocalDateTime changedAt, String code) {
        this.device = device;
        this.changedAt = changedAt;
        this.code = code;
    }
}
