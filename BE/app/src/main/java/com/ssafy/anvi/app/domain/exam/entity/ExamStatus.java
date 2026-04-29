package com.ssafy.anvi.app.domain.exam.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;

import java.sql.Types;
import java.time.LocalDateTime;

@Entity
@Table(name = "exam_status")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExamStatus {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "exam_status_id")
    private Integer id;

    @Column(name = "exam_id", nullable = false)
    private Integer examId;

    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt;

    @Column(nullable = false, columnDefinition = "CHAR(7)")
    @JdbcTypeCode(Types.CHAR)
    private String code;
}
