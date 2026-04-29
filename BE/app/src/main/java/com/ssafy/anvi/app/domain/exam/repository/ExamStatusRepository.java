package com.ssafy.anvi.app.domain.exam.repository;

import com.ssafy.anvi.app.domain.exam.entity.ExamStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ExamStatusRepository extends JpaRepository<ExamStatus, Integer> {

    // 특정 시험의 현재 상태 조회 - 가장 최근 이력 1건
    Optional<ExamStatus> findTopByExamIdOrderByChangedAtDesc(Integer examId);
}
