package com.ssafy.anvi.app.domain.exam.entity;

import com.ssafy.anvi.app.global.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// 시험 Entity <= App Server에서는 조회 전용 Entity
@Entity
@Table(name = "exam")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Exam extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "exam_id")
    private Integer id;

    @Column(name = "proctor_id", nullable = false)
    private Integer proctorId;

    @Column(nullable = false)
    private String title;

    @Column(name = "access_url")
    private String accessUrl;

    @Column(name = "admission_start_at")
    private LocalDateTime admissionStartAt;

    @Column(name = "scheduled_start", nullable = false)
    private LocalDateTime scheduledStart;

    @Column(name = "scheduled_end", nullable = false)
    private LocalDateTime scheduledEnd;

    @Column(name = "max_examinees", nullable = false)
    private Integer maxExaminees;
}
