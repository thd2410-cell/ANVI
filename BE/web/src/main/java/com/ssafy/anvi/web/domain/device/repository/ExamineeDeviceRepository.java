package com.ssafy.anvi.web.domain.device.repository;

import com.ssafy.anvi.web.domain.device.entity.ExamineeDevice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ExamineeDeviceRepository extends JpaRepository<ExamineeDevice, Integer> {

    Optional<ExamineeDevice> findByIdAndDeletedFalse(Integer id);

    /**
     * 응시자의 가장 최근 device 1건.
     * - 정렬 기준은 updated_at DESC
     */
    Optional<ExamineeDevice> findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(Integer examineeId);
}
