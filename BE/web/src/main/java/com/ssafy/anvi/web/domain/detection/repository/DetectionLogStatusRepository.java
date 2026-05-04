package com.ssafy.anvi.web.domain.detection.repository;

import com.ssafy.anvi.web.domain.detection.entity.DetectionLogStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DetectionLogStatusRepository extends JpaRepository<DetectionLogStatus, Integer> {

    /**
     * 최신 1건. PK(id) DESC 를 tie-breaker 로 추가해 동시 INSERT 동률 시에도 결정적 순서 보장.
     */
    Optional<DetectionLogStatus> findTopByDetectionLogIdOrderByChangedAtDescIdDesc(Integer logId);

    /**
     * 상태 이력 조회 — 최신순.
     */
    List<DetectionLogStatus> findByDetectionLogIdOrderByChangedAtDescIdDesc(Integer logId);
}
