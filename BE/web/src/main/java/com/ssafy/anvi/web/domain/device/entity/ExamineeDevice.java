package com.ssafy.anvi.web.domain.device.entity;

import com.ssafy.anvi.web.domain.device.type.AiDelegate;
import com.ssafy.anvi.web.domain.examinee.entity.Examinee;
import com.ssafy.anvi.web.global.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

import java.sql.Types;
import java.time.LocalDateTime;

/**
 * 응시자 기기.
 * App Server 가 INSERT/UPDATE 책임. Web Server 는 read-only 조회만 수행 (책임 분리).
 *
 * 정책:
 * - 동일 기기 재접속 시 UPDATE (created_at 유지, updated_at 갱신)
 * - 다른 기기 변경 시 신규 row INSERT
 * - latest device 판정은 updated_at DESC 기준 (created_at 이 아님)
 */
@Entity
@Table(name = "examinee_device")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExamineeDevice extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "device_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "examinee_id", nullable = false)
    private Examinee examinee;

    @Column(name = "device_model", length = 60)
    private String deviceModel;

    @Column(name = "os_version", length = 30)
    private String osVersion;

    @Column(name = "app_version", length = 15)
    private String appVersion;

    @Column(name = "device_info", columnDefinition = "JSONB")
    @JdbcTypeCode(SqlTypes.JSON)
    private String deviceInfo;

    @Enumerated(EnumType.STRING)
    @Column(name = "ai_delegate", columnDefinition = "CHAR(3)")
    @JdbcTypeCode(Types.CHAR)
    private AiDelegate aiDelegate;

    @Column(name = "last_heartbeat")
    private LocalDateTime lastHeartbeat;

    /**
     * 테스트 fixture용 builder. App Server가 실제 INSERT를 담당하므로 Web 측 운영 코드에서 사용 X.
     */
    @Builder
    protected ExamineeDevice(
            Examinee examinee,
            String deviceModel,
            String osVersion,
            String appVersion,
            String deviceInfo,
            AiDelegate aiDelegate,
            LocalDateTime lastHeartbeat
    ) {
        this.examinee = examinee;
        this.deviceModel = deviceModel;
        this.osVersion = osVersion;
        this.appVersion = appVersion;
        this.deviceInfo = deviceInfo;
        this.aiDelegate = aiDelegate;
        this.lastHeartbeat = lastHeartbeat;
    }
}
