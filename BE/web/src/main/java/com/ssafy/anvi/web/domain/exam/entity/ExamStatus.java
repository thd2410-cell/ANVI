package com.ssafy.anvi.web.domain.exam.entity;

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
 * 시험 상태 이력 (append-only). BaseEntity를 상속하지 않는다 — 이력 자체는 수정/삭제되지 않으므로
 * audit 필드가 불필요하다. `changed_at` 하나로 변경 시점을 직접 기록한다.
 */
@Entity
@Table(name = "exam_status")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExamStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "exam_status_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @Column(nullable = false, columnDefinition = "CHAR(7)")
    @JdbcTypeCode(Types.CHAR)
    private String code;

    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt;

    private ExamStatus(Exam exam, String code) {
        this.exam = exam;
        this.code = code;
        this.changedAt = LocalDateTime.now();
    }

    public static ExamStatus of(Exam exam, String code) {
        return new ExamStatus(exam, code);
    }
}
