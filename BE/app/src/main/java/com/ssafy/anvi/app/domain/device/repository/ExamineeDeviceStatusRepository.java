package com.ssafy.anvi.app.domain.device.repository;

import com.ssafy.anvi.app.domain.device.entity.ExamineeDeviceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ExamineeDeviceStatusRepository extends JpaRepository<ExamineeDeviceStatus, Integer> {
    // 기기의 현재 상태 조회 (상태 전이 유효성 검사에 사용)
    Optional<ExamineeDeviceStatus> findTopByDeviceIdOrderByChangedAtDesc(Integer deviceId);
}
