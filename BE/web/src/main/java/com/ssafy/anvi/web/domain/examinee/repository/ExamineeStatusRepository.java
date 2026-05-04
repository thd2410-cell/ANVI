package com.ssafy.anvi.web.domain.examinee.repository;

import com.ssafy.anvi.web.domain.examinee.entity.ExamineeStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamineeStatusRepository extends JpaRepository<ExamineeStatus, Integer> {

    /**
     * 최신 1건. PK(id) DESC 를 tie-breaker 로 추가해 동시 INSERT 동률 시에도 결정적 순서 보장.
     */
    Optional<ExamineeStatus> findTopByExamineeIdOrderByChangedAtDescIdDesc(Integer examineeId);

    /**
     * 상태 이력. 최신순.
     */
    List<ExamineeStatus> findByExamineeIdOrderByChangedAtDescIdDesc(Integer examineeId);

    /**
     * 응시자가 처음 해당 code 상태로 전이된 시각 조회.
     * 응시자 상세 대시보드의 "접속 시간" 표시용.
     */
    Optional<ExamineeStatus> findFirstByExamineeIdAndCodeOrderByChangedAtAsc(
            Integer examineeId, String code);

    /**
     * 목록의 N+1 회피.
     *
     */
    @Query(value = """
            SELECT DISTINCT ON (examinee_id) examinee_id, code, changed_at
            FROM examinee_status
            WHERE examinee_id IN (:examineeIds)
            ORDER BY examinee_id, changed_at DESC, examinee_status_id DESC
            """, nativeQuery = true)
    List<Object[]> findLatestByExamineeIds(@Param("examineeIds") List<Integer> examineeIds);

    /**
     * 시험에 속한 응시자들의 "최신" 상태 코드별 카운트.
     * 응시자 이력이 0건인 경우는 결과에서 누락 — 호출 측이 (total - sum of code counts) 로 보강 필요.
     */
    @Query(value = """
            WITH latest_status AS (
                SELECT DISTINCT ON (examinee_id) examinee_id, code
                FROM examinee_status
                ORDER BY examinee_id, changed_at DESC, examinee_status_id DESC
            )
            SELECT ls.code, COUNT(*)
            FROM latest_status ls
            JOIN examinee e ON e.examinee_id = ls.examinee_id
            WHERE e.exam_id = :examId
              AND e.deleted = false
            GROUP BY ls.code
            """, nativeQuery = true)
    List<Object[]> countLatestStatusByExamId(@Param("examId") Integer examId);
}
