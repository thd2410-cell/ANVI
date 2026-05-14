package com.ssafy.anvi.web.domain.examinee.repository;

import com.ssafy.anvi.web.domain.examinee.entity.Examinee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamineeRepository extends JpaRepository<Examinee, Integer> {

    Optional<Examinee> findByIdAndDeletedFalse(Integer id);

    /**
     * 시험별 응시자 목록.
     */
    Page<Examinee> findByExamIdAndDeletedFalse(Integer examId, Pageable pageable);

    /**
     * Exam 목록 응답의 examineeCount 채움용. 페이지당 1회 호출 → 단순 count 로 시작.
     */
    long countByExamIdAndDeletedFalse(Integer examId);

    /**
     * 시험 IDs별 응시자 수 batch count.
     */
    @Query(value = """
            SELECT e.exam_id, COUNT(*)
            FROM examinee e
            WHERE e.exam_id IN (:examIds)
              AND e.deleted = false
            GROUP BY e.exam_id
            """, nativeQuery = true)
    List<Object[]> countByExamIdsGroupByExamId(@Param("examIds") List<Integer> examIds);

    /**
     * PIN 충돌 검사.
     */
    boolean existsByExamIdAndPinCodeAndDeletedFalse(Integer examId, String pinCode);

    /**
     * 이메일 중복 검사. 호출자가 trim + lowercase 정규화한 값을 넘기는 전제.
     */
    boolean existsByExamIdAndEmailAndDeletedFalse(Integer examId, String email);

    // 시험 종료 시, 응시자 일괄 상태 전이를 위한 전체 조회
    // 페이지네이션 없이 한번에 가져옴
    List<Examinee> findAllByExamIdAndDeletedFalse(Integer examId);
}
