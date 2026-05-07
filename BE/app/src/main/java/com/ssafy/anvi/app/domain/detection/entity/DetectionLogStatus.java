package com.ssafy.anvi.app.domain.detection.entity;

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
@Table(name = "detection_log_status")
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DetectionLogStatus {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "detection_status_id")
    private Integer id;

    @Column(name = "log_id", nullable = false)
    private Integer logId;

    @CreatedDate
    @Column(name = "changed_at", nullable = false, updatable = false, columnDefinition = "TIMESTAMPTZ")
    private LocalDateTime changedAt;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "code", nullable = false, length = 7)
    private String code;

    public static DetectionLogStatus of(Integer logId, String code) {
        DetectionLogStatus s = new DetectionLogStatus();
        s.logId = logId;
        s.code = code;
        return s;
    }
}
