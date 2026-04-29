package com.ssafy.anvi.web.domain.examinee.entity;

import com.ssafy.anvi.web.domain.exam.entity.Exam;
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

import java.sql.Types;

@Entity
@Table(name = "examinee")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Examinee extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "examinee_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @Column(nullable = false, length = 10)
    private String name;

    @Column(nullable = false, length = 30)
    private String email;

    @Column(name = "pin_code", nullable = false, columnDefinition = "CHAR(6)")
    @JdbcTypeCode(Types.CHAR)
    private String pinCode;

    @Builder
    public Examinee(Exam exam, String name, String email, String pinCode) {
        this.exam = exam;
        this.name = name;
        this.email = email;
        this.pinCode = pinCode;
    }

    /**
     * 전달된 필드 중 "의미 있는 값"만 덮어쓴다 — null 이거나 공백만 있는 값은 무시.
     */
    public void updateInfo(String name, String email) {
        if (name != null && !name.isBlank()) this.name = name;
        if (email != null && !email.isBlank()) this.email = email;
    }

    /**
     * PIN 재발급 시 호출. 호출 측이 충돌 방지(앱 레벨) 후 안전한 PIN 만 넘긴다는 전제.
     */
    public void replacePin(String newPin) {
        this.pinCode = newPin;
    }
}
