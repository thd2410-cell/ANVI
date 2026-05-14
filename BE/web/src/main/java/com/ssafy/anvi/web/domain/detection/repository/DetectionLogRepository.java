package com.ssafy.anvi.web.domain.detection.repository;

import com.ssafy.anvi.web.domain.detection.entity.DetectionLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DetectionLogRepository extends JpaRepository<DetectionLog, Integer> {

    Optional<DetectionLog> findByIdAndDeletedFalse(Integer id);

    /**
     * 응시자 1명의 감지 로그 중 부정 확정만 시간 ASC 정렬해 반환.
     */
    List<DetectionLog> findByExamineeIdAndVerdictTrueAndDeletedFalseOrderByDetectedAtAsc(Integer examineeId);

    /**
     * 응시자 IDs 대상 부정 확정 로그를 응시자/감지시각 오름차순으로 batch 조회.
     */
    List<DetectionLog> findByExamineeIdInAndVerdictTrueAndDeletedFalseOrderByExamineeIdAscDetectedAtAsc(
            List<Integer> examineeIds);

    /**
     * 목록 — examineeId / examId / detectionType / verdictFilter nullable 필터 + offset paging.
     * native query 채택 — JPQL 의 enum 비교는 FQCN 명시 필요 + Hibernate 버전별 quirk 회피.
     * verdictFilter는 VerdictFilter의 name() 문자열.
     * 정렬은 호출부 Pageable의 Sort 가 결정 (서비스에서 detected_at DESC 사용).
     * 권한 검증은 service단(loadExamOwned/loadExamineeOwned)에서 별도 수행.
     */
    @Query(value = """
            SELECT * FROM detection_log d
            WHERE d.deleted = false
              AND (:examineeId    IS NULL OR d.examinee_id = :examineeId)
              AND (:examId        IS NULL OR EXISTS (
                      SELECT 1 FROM examinee e
                      WHERE e.examinee_id = d.examinee_id
                        AND e.exam_id = :examId
                        AND e.deleted = false))
              AND (:detectionType IS NULL OR d.detection_type = :detectionType)
              AND (:verdictFilter IS NULL
                   OR (:verdictFilter = 'PENDING'        AND d.verdict IS NULL)
                   OR (:verdictFilter = 'CONFIRMED'      AND d.verdict = TRUE)
                   OR (:verdictFilter = 'FALSE_POSITIVE' AND d.verdict = FALSE))
            """,
            countQuery = """
            SELECT COUNT(*) FROM detection_log d
            WHERE d.deleted = false
              AND (:examineeId    IS NULL OR d.examinee_id = :examineeId)
              AND (:examId        IS NULL OR EXISTS (
                      SELECT 1 FROM examinee e
                      WHERE e.examinee_id = d.examinee_id
                        AND e.exam_id = :examId
                        AND e.deleted = false))
              AND (:detectionType IS NULL OR d.detection_type = :detectionType)
              AND (:verdictFilter IS NULL
                   OR (:verdictFilter = 'PENDING'        AND d.verdict IS NULL)
                   OR (:verdictFilter = 'CONFIRMED'      AND d.verdict = TRUE)
                   OR (:verdictFilter = 'FALSE_POSITIVE' AND d.verdict = FALSE))
            """,
            nativeQuery = true)
    Page<DetectionLog> findByFilters(
            @Param("examineeId") Integer examineeId,
            @Param("examId") Integer examId,
            @Param("detectionType") String detectionType,
            @Param("verdictFilter") String verdictFilter,
            Pageable pageable);

    // ============================================================ 응시자 단위 통계

    /**
     * 응시자별 detection_type 별 카운트.
     * 결과 row = [detectionType: String, count: Long] — 보통 2개 row (CHEATING, SUSPICIOUS).
     */
    @Query(value = """
            SELECT detection_type, COUNT(*)
            FROM detection_log
            WHERE examinee_id = :examineeId AND deleted = false
            GROUP BY detection_type
            """, nativeQuery = true)
    List<Object[]> countByDetectionTypeForExaminee(@Param("examineeId") Integer examineeId);

    /**
     * 응시자별 verdict 별 카운트 (PostgreSQL FILTER 절로 한 번의 SELECT).
     */
    @Query(value = """
            SELECT
                COUNT(*) FILTER (WHERE verdict IS NULL) AS pending,
                COUNT(*) FILTER (WHERE verdict = TRUE) AS confirmed,
                COUNT(*) FILTER (WHERE verdict = FALSE) AS false_positive
            FROM detection_log
            WHERE examinee_id = :examineeId AND deleted = false
            """, nativeQuery = true)
    Object[] countByVerdictForExaminee(@Param("examineeId") Integer examineeId);

    /**
     * 응시자별 vlm_scenario 별 카운트 (NULL 제외, count DESC).
     * 결과 row = [vlmScenario: String, count: Long].
     */
    @Query(value = """
            SELECT vlm_scenario, COUNT(*)
            FROM detection_log
            WHERE examinee_id = :examineeId
              AND deleted = false
              AND vlm_scenario IS NOT NULL
            GROUP BY vlm_scenario
            ORDER BY COUNT(*) DESC
            """, nativeQuery = true)
    List<Object[]> countByVlmScenarioForExaminee(@Param("examineeId") Integer examineeId);

    // ============================================================ 시험 단위 통계

    /**
     * 시험별 detection_type 별 카운트.
     * 결과 row = [detectionType: String, count: Long].
     */
    @Query(value = """
            SELECT d.detection_type, COUNT(*)
            FROM detection_log d
            JOIN examinee e ON e.examinee_id = d.examinee_id
            WHERE e.exam_id = :examId
              AND d.deleted = false
              AND e.deleted = false
            GROUP BY d.detection_type
            """, nativeQuery = true)
    List<Object[]> countByDetectionTypeForExam(@Param("examId") Integer examId);

    /**
     * 시험별 verdict 별 카운트 (PostgreSQL FILTER 절).
     */
    @Query(value = """
            SELECT
                COUNT(*) FILTER (WHERE d.verdict IS NULL) AS pending,
                COUNT(*) FILTER (WHERE d.verdict = TRUE) AS confirmed,
                COUNT(*) FILTER (WHERE d.verdict = FALSE) AS false_positive
            FROM detection_log d
            JOIN examinee e ON e.examinee_id = d.examinee_id
            WHERE e.exam_id = :examId
              AND d.deleted = false
              AND e.deleted = false
            """, nativeQuery = true)
    Object[] countByVerdictForExam(@Param("examId") Integer examId);

    // ============================================================ 응시자 IDs batch 통계

    /**
     * 페이지의 응시자 IDs 에 대해 (examinee_id, detection_type) 별 카운트 집계.
     * 1번의 SELECT 로 N+1 회피.
     */
    @Query(value = """
            SELECT d.examinee_id, d.detection_type, COUNT(*)
            FROM detection_log d
            JOIN examinee e ON e.examinee_id = d.examinee_id
            WHERE d.examinee_id IN (:examineeIds)
              AND d.deleted = false
              AND e.deleted = false
            GROUP BY d.examinee_id, d.detection_type
            """, nativeQuery = true)
    List<Object[]> countByExamineeIdsGroupByType(@Param("examineeIds") List<Integer> examineeIds);
}
