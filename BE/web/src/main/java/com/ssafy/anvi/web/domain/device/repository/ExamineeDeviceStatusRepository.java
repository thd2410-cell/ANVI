package com.ssafy.anvi.web.domain.device.repository;

import com.ssafy.anvi.web.domain.device.entity.ExamineeDeviceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamineeDeviceStatusRepository extends JpaRepository<ExamineeDeviceStatus, Integer> {

    /**
     * 최신 1건 (현재 상태). PK(id) DESC 를 tie-breaker 로 추가해 동시 INSERT 동률 시에도 결정적 순서 보장.
     */
    Optional<ExamineeDeviceStatus> findTopByDeviceIdOrderByChangedAtDescIdDesc(Integer deviceId);

    /**
     * 상태 이력. 최신순.
     */
    List<ExamineeDeviceStatus> findByDeviceIdOrderByChangedAtDescIdDesc(Integer deviceId);

    /**
     * 시험에 속한 응시자들의 latest device의 latest 상태별 카운트.
     * 시험 dashboard의 disconnected (DEV_DIS) 카운트 집계용.
     *
     * 처리 절차
     * 1. latest_device — 응시자별 가장 최근 device 1건 추출 (updated_at DESC)
     * 2. latest_status — 각 device의 가장 최근 status 1건 추출 (changed_at DESC)
     * 3. status code 별 GROUP BY COUNT
     */
    @Query(value = """
            WITH latest_device AS (
                SELECT DISTINCT ON (d.examinee_id) d.examinee_id, d.device_id
                FROM examinee_device d
                JOIN examinee e ON e.examinee_id = d.examinee_id
                WHERE e.exam_id = :examId
                  AND d.deleted = false
                  AND e.deleted = false
                ORDER BY d.examinee_id, d.updated_at DESC, d.device_id DESC
            ),
            latest_status AS (
                SELECT DISTINCT ON (s.device_id) s.device_id, s.code
                FROM examinee_device_status s
                WHERE s.device_id IN (SELECT device_id FROM latest_device)
                ORDER BY s.device_id, s.changed_at DESC, s.device_status_id DESC
            )
            SELECT ls.code, COUNT(*)
            FROM latest_status ls
            GROUP BY ls.code
            """, nativeQuery = true)
    List<Object[]> countLatestStatusByExamId(@Param("examId") Integer examId);
}
