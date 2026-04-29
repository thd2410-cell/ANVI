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
}
