package com.ssafy.anvi.app.domain.detection.entity;

import com.ssafy.anvi.app.global.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "detection_log")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DetectionLog extends BaseEntity {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "log_id")
    private Integer id;

    @Column(name = "examinee_id", nullable = false)
    private Integer examineeId;

    @Column(name = "detected_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private LocalDateTime detectedAt;

    @Column(name = "detection_type", nullable = false, length = 10)
    private String detectionType;

    @Column(name = "vlm_result", columnDefinition = "TEXT")
    private String vlmResult;

    @Column(name = "vlm_scenario", columnDefinition = "CHAR(10)")
    @JdbcTypeCode(SqlTypes.CHAR)
    private String vlmScenario;

    @Column(name = "confidence", precision = 5, scale = 4)
    private BigDecimal confidence;

    @Column(name = "image_url", length = 300)
    private String imageUrl;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_inference", columnDefinition = "JSONB")
    private Map<String, Object> rawInference;

    @Column(name = "verdict")
    private Boolean verdict;

    public static DetectionLog create(Integer examineeId, LocalDateTime detectedAt,
                                      String detectionType, String vlmResult,
                                      String vlmScenario, BigDecimal confidence,
                                      Map<String, Object> rawInference) {
        DetectionLog log = new DetectionLog();
        log.examineeId = examineeId;
        log.detectedAt = detectedAt;
        log.detectionType = detectionType;
        log.vlmResult = vlmResult;
        log.vlmScenario = vlmScenario;
        log.confidence = confidence;
        log.rawInference = rawInference;
        return log;
    }

    public void updateImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
}
