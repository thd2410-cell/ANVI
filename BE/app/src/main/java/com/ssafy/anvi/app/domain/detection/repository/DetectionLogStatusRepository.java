package com.ssafy.anvi.app.domain.detection.repository;

import com.ssafy.anvi.app.domain.detection.entity.DetectionLogStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DetectionLogStatusRepository extends JpaRepository<DetectionLogStatus, Integer> {
}
