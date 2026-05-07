package com.ssafy.anvi.app.domain.detection.repository;

import com.ssafy.anvi.app.domain.detection.entity.DetectionLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DetectionLogRepository extends JpaRepository<DetectionLog, Integer> {
    Optional<DetectionLog> findByIdAndDeletedFalse(Integer id);
}
