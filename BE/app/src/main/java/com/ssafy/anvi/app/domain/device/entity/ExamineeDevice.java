package com.ssafy.anvi.app.domain.device.entity;

import com.ssafy.anvi.app.domain.exam.entity.Examinee;
import com.ssafy.anvi.app.global.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "examinee_device")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExamineeDevice extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "device_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "examinee_id", nullable = false)
    private Examinee examinee;

    @Column(name = "device_model", length = 60)
    private String deviceModel;

    @Column(name = "os_version", length = 30)
    private String osVersion;

    @Column(name ="app_version", length = 15)
    private String appVersion;

    @Column(name = "device_info", columnDefinition = "JSONB")
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> deviceInfo;

    @Column(name = "ai_delegate", columnDefinition = "CHAR(3)")
    @JdbcTypeCode(SqlTypes.CHAR)
    private String aiDelegate;

    @Column(name = "last_heartbeat", columnDefinition = "TIMESTAMPTZ")
    private LocalDateTime lastHeartbeat;

    public static ExamineeDevice create(Examinee examinee, String deviceModel, String osVersion, String appVersion, Map<String, Object> deviceInfo) {
        ExamineeDevice device = new ExamineeDevice();
        device.examinee = examinee;
        device.deviceModel = deviceModel;
        device.osVersion = osVersion;
        device.appVersion = appVersion;
        device.deviceInfo = deviceInfo;

        return device;
    }

    public void updateInfo(String deviceModel, String osVersion, String appVersion, Map<String, Object> deviceInfo) {
        this.deviceModel = deviceModel;
        this.osVersion = osVersion;
        this.appVersion = appVersion;
        this.deviceInfo = deviceInfo;
    }

    public void updateAiDelegate(String aiDelegate) { this.aiDelegate = aiDelegate; }
    public void updateLastHeartbeat(LocalDateTime time) { this.lastHeartbeat = time; }
}
