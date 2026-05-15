package com.ssafy.anvi.web.domain.exam.entity;

import com.ssafy.anvi.web.domain.proctor.entity.Proctor;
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

import java.time.LocalDateTime;

@Entity
@Table(name = "exam")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Exam extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "exam_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proctor_id", nullable = false)
    private Proctor proctor;

    @Column(nullable = false, length = 50)
    private String title;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(columnDefinition = "TEXT")
    private String description;

    /**
     * 응시 진입용 UUID 토큰. DB에는 UUID 문자열만 저장하고, 응답 시 `${anvi.base-url}/exam/{uuid}` 로 조립한다.
     */
    @Column(name = "access_url", length = 300)
    private String accessUrl;

    @Column(name = "admission_start_at")
    private LocalDateTime admissionStartAt;

    @Column(name = "scheduled_start", nullable = false)
    private LocalDateTime scheduledStart;

    @Column(name = "scheduled_end", nullable = false)
    private LocalDateTime scheduledEnd;

    @Column(name = "duration_minutes")
    private Short durationMinutes;

    @Column(name = "max_examinees", nullable = false)
    private Short maxExaminees;

    @Builder
    public Exam(
            Proctor proctor,
            String title,
            String description,
            String accessUrl,
            LocalDateTime admissionStartAt,
            LocalDateTime scheduledStart,
            LocalDateTime scheduledEnd,
            Short durationMinutes,
            Short maxExaminees
    ) {
        this.proctor = proctor;
        this.title = title;
        this.description = description;
        this.accessUrl = accessUrl;
        this.admissionStartAt = admissionStartAt;
        this.scheduledStart = scheduledStart;
        this.scheduledEnd = scheduledEnd;
        this.durationMinutes = durationMinutes;
        this.maxExaminees = maxExaminees;
    }

    /**
     * 전달된 필드 중 null 이 아닌 것만 덮어쓴다.
     * `accessUrl`/`proctor` 는 수정 대상에서 제외 — 불변.
     */
    public void updateExamInfo(
            String title,
            String description,
            LocalDateTime admissionStartAt,
            LocalDateTime scheduledStart,
            LocalDateTime scheduledEnd,
            Short durationMinutes,
            Short maxExaminees
    ) {
        if (title != null) this.title = title;
        if (description != null) this.description = description;
        if (admissionStartAt != null) this.admissionStartAt = admissionStartAt;
        if (scheduledStart != null) this.scheduledStart = scheduledStart;
        if (scheduledEnd != null) this.scheduledEnd = scheduledEnd;
        if (durationMinutes != null) this.durationMinutes = durationMinutes;
        if (maxExaminees != null) this.maxExaminees = maxExaminees;
    }
}
