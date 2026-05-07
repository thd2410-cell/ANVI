package com.ssafy.anvi.web.domain.precheck.repository;

import com.ssafy.anvi.web.domain.precheck.entity.PrecheckResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PrecheckResultRepository extends JpaRepository<PrecheckResult, Integer> {

    /**
     * device의 가장 최근 precheck 결과 1건.
     * - 1:N 관계라 같은 device에 여러 precheck row 존재 가능 — latest 1건만 반환
     * - 정렬: updated_at DESC, precheck_id DESC
     */
    Optional<PrecheckResult> findFirstByDeviceIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(
            Integer deviceId);

    /**
     * 응시자 IDs batch — 각 응시자의 latest device의 latest precheck.allPassed 집계.
     * ExamineeService.list의 precheckDone 채움용 (N+1 회피).
     *
     * 처리 절차
     * 1. latest_device — 응시자별 가장 최근 device 1건 추출 (updated_at DESC)
     * 2. latest_precheck — 각 device의 가장 최근 precheck 1건 추출 (updated_at DESC)
     * 3. LEFT JOIN — precheck row 없는 응시자도 결과에 포함, all_passed = NULL
     *
     * 반환 계약: 각 row의 all_passed는 Boolean (nullable). precheck row 미존재 시 NULL.
     */
    @Query(value = """
            WITH latest_device AS (
                SELECT DISTINCT ON (d.examinee_id) d.examinee_id, d.device_id
                FROM examinee_device d
                WHERE d.examinee_id IN (:examineeIds) AND d.deleted = false
                ORDER BY d.examinee_id, d.updated_at DESC, d.device_id DESC
            ),
            latest_precheck AS (
                SELECT DISTINCT ON (p.device_id)
                       p.device_id,
                       p.identity_verified,
                       p.environment_verified,
                       p.camera_position_verified,
                       p.battery_optimization_off
                FROM precheck_result p
                WHERE p.device_id IN (SELECT device_id FROM latest_device)
                  AND p.deleted = false
                ORDER BY p.device_id, p.updated_at DESC, p.precheck_id DESC
            )
            SELECT ld.examinee_id,
                   (lp.identity_verified
                    AND lp.environment_verified
                    AND lp.camera_position_verified
                    AND lp.battery_optimization_off) AS all_passed
            FROM latest_device ld
            LEFT JOIN latest_precheck lp ON lp.device_id = ld.device_id
            """, nativeQuery = true)
    List<Object[]> findAllPassedByExamineeIds(@Param("examineeIds") List<Integer> examineeIds);
}
