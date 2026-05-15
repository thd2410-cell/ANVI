package com.ssafy.anvi.app.domain.exam.repository;

import com.ssafy.anvi.app.domain.exam.entity.ExamineeStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ExamineeStatusRepository extends JpaRepository<ExamineeStatus,Integer> {
    // 응시자의 현재 상태 조회 - 가장 최근 이력 1건
    Optional<ExamineeStatus> findTopByExamineeIdOrderByChangedAtDesc(Integer examineeId);
}