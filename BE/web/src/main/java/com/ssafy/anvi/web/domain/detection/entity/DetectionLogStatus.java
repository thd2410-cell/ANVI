package com.ssafy.anvi.web.domain.detection.entity;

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
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;

import java.sql.Types;
import java.time.LocalDateTime;

/**
 * 감지 로그 리뷰 상태 이력.
 */
@Entity
@Table(name = "detection_log_status")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DetectionLogStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "detection_status_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "log_id", nullable = false)
    private DetectionLog detectionLog;

    @Column(nullable = false, columnDefinition = "CHAR(7)")
    @JdbcTypeCode(Types.CHAR)
    private String code;

    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt;

    private DetectionLogStatus(DetectionLog detectionLog, String code) {
        this.detectionLog = detectionLog;
        this.code = code;
        this.changedAt = LocalDateTime.now();
    }

    public static DetectionLogStatus of(DetectionLog detectionLog, String code) {
        return new DetectionLogStatus(detectionLog, code);
    }
}
