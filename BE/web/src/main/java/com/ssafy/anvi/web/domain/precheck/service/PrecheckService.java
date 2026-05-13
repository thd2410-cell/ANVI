package com.ssafy.anvi.web.domain.precheck.service;

import com.ssafy.anvi.web.domain.device.entity.ExamineeDevice;
import com.ssafy.anvi.web.domain.device.repository.ExamineeDeviceRepository;
import com.ssafy.anvi.web.domain.examinee.entity.Examinee;
import com.ssafy.anvi.web.domain.examinee.repository.ExamineeRepository;
import com.ssafy.anvi.web.domain.precheck.dto.PrecheckResponseDto;
import com.ssafy.anvi.web.domain.precheck.entity.PrecheckResult;
import com.ssafy.anvi.web.domain.precheck.repository.PrecheckResultRepository;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * 응시자 사전 점검 도메인 서비스.
 * App Server가 INSERT 책임. Web Server는 read-only.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PrecheckService {

    private final PrecheckResultRepository precheckResultRepository;
    private final ExamineeRepository examineeRepository;
    private final ExamineeDeviceRepository examineeDeviceRepository;

    /**
     * 응시자 사전 점검 결과 조회.
     * 응시자의 latest device의 latest precheck 1건을 반환한다.
     * 권한 검증: 응시자가 본 감독관 소유인지 확인. 미존재/타 감독관은 모두 EXAMINEE_NOT_FOUND.
     * - 응시자에게 device가 없으면 DEVICE_NOT_REGISTERED
     * - device는 있는데 precheck가 없으면 PRECHECK_NOT_PERFORMED
     */
    public PrecheckResponseDto.Result getByExaminee(Integer proctorId, Integer examineeId) {
        Examinee examinee = loadExamineeOwned(proctorId, examineeId);
        ExamineeDevice device = examineeDeviceRepository
                .findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(examinee.getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.DEVICE_NOT_REGISTERED));
        PrecheckResult precheck = precheckResultRepository
                .findFirstByDeviceIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(device.getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.PRECHECK_NOT_PERFORMED));
        return PrecheckResponseDto.Result.from(precheck);
    }

    // ============================================================ read model helpers
    // ExamineeService가 호출. 권한 검증은 호출자가 이미 수행한 응시자 ID 가정.

    /**
     * 응시자의 latest precheck 결과 조회.
     * device가 없거나 precheck가 없으면 null 반환.
     */
    public PrecheckResponseDto.Result resolvePrecheckOrNull(Integer examineeId) {
        Optional<ExamineeDevice> device = examineeDeviceRepository
                .findFirstByExamineeIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(examineeId);
        if (device.isEmpty()) return null;
        return precheckResultRepository
                .findFirstByDeviceIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(device.get().getId())
                .map(PrecheckResponseDto.Result::from)
                .orElse(null);
    }

    /**
     * 응시자 IDs batch — 각 응시자의 precheckDone 여부.
     * - list의 N+1 회피용 (단일 CTE 쿼리)
     * - 빈 IN-list면 빈 Map 반환 (native query 우회)
     * - 결과에서 precheck 미존재 응시자는 all_passed = NULL이라 Boolean.TRUE.equals(...)로 false 정규화
     * - 결과 row 자체에 없는 응시자 (device도 없는 경우)는 호출자에서 getOrDefault(false)로 처리
     */
    public Map<Integer, Boolean> resolvePrecheckDoneByExamineeIds(List<Integer> examineeIds) {
        if (examineeIds.isEmpty()) return Map.of();
        Map<Integer, Boolean> result = new HashMap<>();
        for (Object[] row : precheckResultRepository.findAllPassedByExamineeIds(examineeIds)) {
            Integer examineeId = ((Number) row[0]).intValue();
            Boolean allPassed = (Boolean) row[1];
            result.put(examineeId, Boolean.TRUE.equals(allPassed));
        }
        return result;
    }

    // ==================================================================== helpers

    /**
     * 응시자 조회 + 소유권 검증.
     * 미존재 또는 타 감독관 소유면 모두 EXAMINEE_NOT_FOUND를 던진다 (resource ID enumeration 방지).
     */
    private Examinee loadExamineeOwned(Integer proctorId, Integer examineeId) {
        Examinee examinee = examineeRepository.findByIdAndDeletedFalse(examineeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXAMINEE_NOT_FOUND));
        if (!Objects.equals(examinee.getExam().getProctor().getId(), proctorId)) {
            throw new BusinessException(ErrorCode.EXAMINEE_NOT_FOUND);
        }
        return examinee;
    }
}
