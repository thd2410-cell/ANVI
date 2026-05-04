package com.ssafy.anvi.app.domain.device.repository;

import com.ssafy.anvi.app.domain.device.entity.ExamineeDevice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ExamineeDeviceRepository extends JpaRepository<ExamineeDevice, Integer> {
    // 해당 응시자의 가장 최신 기기 레코드 조회 (재접속 시 재사용 판단)
    Optional<ExamineeDevice> findTopByExaminee_IdAndDeletedFalseOrderByCreatedAtDesc(Integer examineeId);

    // 기기 소유권 검증 시 사용 (deleted된 기기는 조회 불가)
    Optional<ExamineeDevice> findByIdAndDeletedFalse(Integer id);
}
