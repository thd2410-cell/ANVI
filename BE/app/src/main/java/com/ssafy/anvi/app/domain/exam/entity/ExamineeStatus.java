package com.ssafy.anvi.app.domain.exam.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.sql.Types;
import java.time.LocalDateTime;

// 시험 응시자 상태 이력 관리 엔티티
@Entity
@Table(name = "examinee_status")
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExamineeStatus {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "examinee_status_id")
    private Integer id;

    @Column(name = "examinee_id", nullable = false)
    private Integer examineeId;

    @CreatedDate
    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt;

    @Column(nullable = false, columnDefinition = "CHAR(7)")
    @JdbcTypeCode(Types.CHAR)
    private String code;

    public static ExamineeStatus of(Integer examineeId, String code) {
        ExamineeStatus status = new ExamineeStatus();
        status.examineeId = examineeId;
        status.code = code;
        return status;
    }
}
