package com.ssafy.anvi.app.domain.device.repository;

import com.ssafy.anvi.app.domain.device.entity.PrecheckResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PrecheckResultRepository extends JpaRepository<PrecheckResult, Integer> {
    // 현재 세션의 precheck 조회: 기기 등록 시 생성된 가장 최신 레코드
    Optional<PrecheckResult> findTopByDevice_IdAndDeletedFalseOrderByCreatedAtDesc(Integer deviceId);
}
