package com.ssafy.anvi.web.domain.exam.repository;

import com.ssafy.anvi.web.domain.exam.entity.ExamStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamStatusRepository extends JpaRepository<ExamStatus, Integer> {

    /**
     * 최신 1건 조회. `changed_at` 단독으로는 동시 INSERT 시 동률이 가능하므로
     * PK(`id`) DESC 를 tie-breaker 로 추가해 결정적 순서를 보장한다.
     */
    Optional<ExamStatus> findTopByExamIdOrderByChangedAtDescIdDesc(Integer examId);

    List<ExamStatus> findByExamIdOrderByChangedAtDescIdDesc(Integer examId);

    /**
     * 목록 API의 N+1 방지용. examIds 리스트로 각 exam의 최신 상태 1건을 일괄 조회한다.
     * PostgreSQL `DISTINCT ON` 사용 — (exam_id, changed_at DESC, exam_status_id DESC) 정렬에서 첫 행 선택.
     * tie-breaker(exam_status_id DESC) 로 changed_at 동률 시에도 결정적이다.
     *
     * @return Object[] = {exam_id: Integer, code: String, changed_at: Timestamp}
     */
    @Query(value = """
            SELECT DISTINCT ON (exam_id) exam_id, code, changed_at
            FROM exam_status
            WHERE exam_id IN (:examIds)
            ORDER BY exam_id, changed_at DESC, exam_status_id DESC
            """, nativeQuery = true)
    List<Object[]> findLatestByExamIds(@Param("examIds") List<Integer> examIds);
}
