package com.ssafy.anvi.web.domain.detection.entity;

import com.ssafy.anvi.web.domain.detection.type.DetectionType;
import com.ssafy.anvi.web.domain.examinee.entity.Examinee;
import com.ssafy.anvi.web.global.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

import java.math.BigDecimal;
import java.sql.Types;
import java.time.LocalDateTime;

/**
 * AI 감지 로그.
 * App Server 가 INSERT 하고, Web Server 는 read + verdict update 만 한다 (책임 분리).
 * raw_inference 는 JSONB 로 저장 — 원본 추론 객체 (detected_objects, bbox 등) 보존용.
 */
@Entity
@Table(name = "detection_log")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DetectionLog extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "log_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "examinee_id", nullable = false)
    private Examinee examinee;

    @Column(name = "detected_at", nullable = false)
    private LocalDateTime detectedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "detection_type", nullable = false, length = 10)
    private DetectionType detectionType;

    @Column(name = "vlm_result", columnDefinition = "TEXT")
    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    private String vlmResult;

    @Column(name = "vlm_scenario", columnDefinition = "CHAR(10)")
    @JdbcTypeCode(Types.CHAR)
    private String vlmScenario;

    @Column(precision = 5, scale = 4)
    private BigDecimal confidence;

    @Column(name = "image_url", length = 300)
    private String imageUrl;

    @Column(name = "raw_inference", columnDefinition = "JSONB")
    @JdbcTypeCode(SqlTypes.JSON)
    private String rawInference;

    /** NULL=미판정, TRUE=부정행위 확정, FALSE=오탐 처리. */
    @Column(name = "verdict")
    private Boolean verdict;

    @Builder
    public DetectionLog(
            Examinee examinee,
            LocalDateTime detectedAt,
            DetectionType detectionType,
            String vlmResult,
            String vlmScenario,
            BigDecimal confidence,
            String imageUrl,
            String rawInference
    ) {
        this.examinee = examinee;
        this.detectedAt = detectedAt;
        this.detectionType = detectionType;
        this.vlmResult = vlmResult;
        this.vlmScenario = vlmScenario;
        this.confidence = confidence;
        this.imageUrl = imageUrl;
        this.rawInference = rawInference;
        this.verdict = null;
    }

    /**
     * 감독관 판정.
     * 정정 허용 — 한 번 판정 후에도 다시 호출 가능 (CONFIRMED ↔ FALSE_POSITIVE).
     * 호출 측이 detection_log_status 이력도 함께 INSERT 해야 한다.
     */
    public void markVerdict(boolean verdict) {
        this.verdict = verdict;
    }
}
