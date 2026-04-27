package com.ssafy.anvi.web.domain.proctor.entity;

import com.ssafy.anvi.web.global.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;

import java.sql.Types;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "proctor",
        uniqueConstraints = @UniqueConstraint(name = "uq_proctor_email", columnNames = "email")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Proctor extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "proctor_id")
    private Integer id;

    @Column(nullable = false, length = 30)
    private String email;

    @Column(nullable = false, columnDefinition = "CHAR(60)")
    @JdbcTypeCode(Types.CHAR)
    private String password;

    @Column(nullable = false, length = 10)
    private String name;

    @Column(columnDefinition="CHAR(11)")
    @JdbcTypeCode(Types.CHAR)
    private String phone;

    @Column(length = 20)
    private String organization;

    @Column(nullable = false)
    private Boolean admin;

    @Column(nullable = false)
    private Boolean active;

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    @Builder
    public Proctor(String email, String password, String name, String phone, String organization) {
        this.email = email;
        this.password = password;
        this.name = name;
        this.phone = phone;
        this.organization = organization;
        this.admin = false;
        this.active = true;
    }

    public void updateProfile(String name, String phone, String organization) {
        if (name != null) this.name = name;
        if (phone != null) this.phone = phone;
        if (organization != null) this.organization = organization;
    }

    public void changePassword(String hashedPassword) {
        this.password = hashedPassword;
    }

    public void markLoginAt() {
        this.lastLoginAt = LocalDateTime.now();
    }
}
