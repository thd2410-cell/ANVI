package com.ssafy.anvi.web.domain.exam.repository;

import com.ssafy.anvi.web.domain.exam.entity.Exam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ExamRepository extends JpaRepository<Exam, Integer> {

    Optional<Exam> findByIdAndDeletedFalse(Integer id);

    /**
     * 안전망/레거시 호환용 단순 페이징 조회. 신규 대시보드 화면은 findCursor 사용.
     */
    Page<Exam> findByProctorIdAndDeletedFalse(Integer proctorId, Pageable pageable);

    /**
     * 달력용 — 월 범위에 시작 일자가 속한 시험 전부 조회.
     * 정렬은 service 의 그룹핑 로직과 무관해 미지정.
     */
    @Query("""
            SELECT e FROM Exam e
            WHERE e.proctor.id = :proctorId
              AND e.deleted = false
              AND e.scheduledStart >= :startInclusive
              AND e.scheduledStart <  :endExclusive
            """)
    List<Exam> findAllInMonth(@Param("proctorId") Integer proctorId,
                              @Param("startInclusive") LocalDateTime startInclusive,
                              @Param("endExclusive") LocalDateTime endExclusive);

    /**
     * 당일 시험 — 선택 날짜 범위 + offset paging.
     * 정렬은 호출부의 {@link Pageable} 의 Sort 가 결정 (대시보드는 scheduledStart ASC).
     */
    @Query(value = """
            SELECT e FROM Exam e
            WHERE e.proctor.id = :proctorId
              AND e.deleted = false
              AND e.scheduledStart >= :startInclusive
              AND e.scheduledStart <  :endExclusive
            """,
            countQuery = """
            SELECT COUNT(e) FROM Exam e
            WHERE e.proctor.id = :proctorId
              AND e.deleted = false
              AND e.scheduledStart >= :startInclusive
              AND e.scheduledStart <  :endExclusive
            """)
    Page<Exam> findByProctorIdAndDateRange(@Param("proctorId") Integer proctorId,
                                           @Param("startInclusive") LocalDateTime startInclusive,
                                           @Param("endExclusive") LocalDateTime endExclusive,
                                           Pageable pageable);

    /**
     * 전체 무한 스크롤 — status 필터 + cursor 기반 페이징.
     *
     * 동작:
     *   - {@code statusFilterEmpty=true} 면 status 조건 무시 (Hibernate 의 빈 IN-list 회피).
     *   - cursor 가 null 이면 첫 페이지.
     *   - 정렬은 {@code directionAsc} 로 (scheduled_start, exam_id) 튜플 기준 ASC/DESC 한 번에 결정.
     *   - 호출부에서 limit+1 을 넘겨 hasNext 여부를 판정한다.
     *
     * 의존:
     *   - PostgreSQL `LATERAL` join — 각 exam 의 최신 상태 1건만 매칭.
     *   - 튜플 비교 `(a, b) > (c, d)` — sql:1999 표준이지만 PostgreSQL 에서 안정적으로 동작.
     */
    @Query(value = """
            SELECT e.* FROM exam e
            LEFT JOIN LATERAL (
                SELECT code FROM exam_status
                WHERE exam_id = e.exam_id
                ORDER BY changed_at DESC, exam_status_id DESC
                LIMIT 1
            ) latest ON TRUE
            WHERE e.proctor_id = :proctorId
              AND e.deleted = false
              AND ( :statusFilterEmpty = TRUE
                    OR COALESCE(latest.code, 'EXM_SCH') IN (:statusCodes) )
              AND ( CAST(:cursorTs AS TIMESTAMP) IS NULL
                    OR (:directionAsc = TRUE  AND (e.scheduled_start, e.exam_id) > (CAST(:cursorTs AS TIMESTAMP), :cursorId))
                    OR (:directionAsc = FALSE AND (e.scheduled_start, e.exam_id) < (CAST(:cursorTs AS TIMESTAMP), :cursorId)) )
            ORDER BY
              CASE WHEN :directionAsc = TRUE  THEN e.scheduled_start END ASC,
              CASE WHEN :directionAsc = TRUE  THEN e.exam_id        END ASC,
              CASE WHEN :directionAsc = FALSE THEN e.scheduled_start END DESC,
              CASE WHEN :directionAsc = FALSE THEN e.exam_id        END DESC
            LIMIT :limitPlusOne
            """, nativeQuery = true)
    List<Exam> findCursor(@Param("proctorId") Integer proctorId,
                          @Param("statusCodes") List<String> statusCodes,
                          @Param("statusFilterEmpty") boolean statusFilterEmpty,
                          @Param("cursorTs") LocalDateTime cursorTs,
                          @Param("cursorId") Integer cursorId,
                          @Param("directionAsc") boolean directionAsc,
                          @Param("limitPlusOne") int limitPlusOne);
}
