package com.ssafy.anvi.app.domain.exam.repository;

import com.ssafy.anvi.app.domain.exam.entity.Exam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ExamRepository extends JpaRepository<Exam, Integer> {
    Optional<Exam> findByAccessUrlAndDeletedFalse(String accessUrl);
}
