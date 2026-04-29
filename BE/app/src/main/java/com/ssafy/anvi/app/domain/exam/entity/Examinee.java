package com.ssafy.anvi.app.domain.exam.entity;

import com.ssafy.anvi.app.global.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;

import java.sql.Types;

// 시험 응시자 엔티티, PIN을 이용하여 로그인(별도의 회원가입 존재 X)
@Entity
@Table(name = "examinee")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Examinee extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "examinee_id")
    private Integer id;

    @Column(name = "exam_id", nullable = false)
    private Integer examId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String email;

    @Column(name = "pin_code", nullable = false, columnDefinition = "CHAR(6)")
    @JdbcTypeCode(Types.CHAR)
    private String pinCode;
}
