package com.ssafy.anvi.web.domain.examinee.entity;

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
 * 응시자 상태 이력 (append-only). BaseEntity 미상속 — 이력은 수정/삭제되지 않으므로 audit 필드 불필요.
 * code 는 `TKR_REG`/`TKR_CON`/`TKR_CMP`/`TKR_ABS` 등 7자 고정 → CHAR(7).
 */
@Entity
@Table(name = "examinee_status")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExamineeStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "examinee_status_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "examinee_id", nullable = false)
    private Examinee examinee;

    @Column(nullable = false, columnDefinition = "CHAR(7)")
    @JdbcTypeCode(Types.CHAR)
    private String code;

    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt;

    private ExamineeStatus(Examinee examinee, String code) {
        this.examinee = examinee;
        this.code = code;
        this.changedAt = LocalDateTime.now();
    }

    public static ExamineeStatus of(Examinee examinee, String code) {
        return new ExamineeStatus(examinee, code);
    }
}
