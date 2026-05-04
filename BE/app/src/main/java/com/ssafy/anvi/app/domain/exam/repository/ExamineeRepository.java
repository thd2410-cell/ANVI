package com.ssafy.anvi.app.domain.exam.repository;

import com.ssafy.anvi.app.domain.exam.entity.Examinee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ExamineeRepository extends JpaRepository<Examinee,Integer> {

    // PIN 로그인 검증
    Optional<Examinee> findByExamIdAndPinCodeAndDeletedFalse(Integer examId, String pinCode);

    Optional<Examinee> findByIdAndDeletedFalse(Integer examineeId);
}
