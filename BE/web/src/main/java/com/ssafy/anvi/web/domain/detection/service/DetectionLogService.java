package com.ssafy.anvi.web.domain.detection.service;

import com.ssafy.anvi.web.domain.detection.dto.DetectionLogRequestDto;
import com.ssafy.anvi.web.domain.detection.dto.DetectionLogResponseDto;
import com.ssafy.anvi.web.domain.detection.entity.DetectionLog;
import com.ssafy.anvi.web.domain.detection.entity.DetectionLogStatus;
import com.ssafy.anvi.web.domain.detection.repository.DetectionLogRepository;
import com.ssafy.anvi.web.domain.detection.repository.DetectionLogStatusRepository;
import com.ssafy.anvi.web.domain.detection.type.DetectionLogStatusCode;
import com.ssafy.anvi.web.domain.detection.type.DetectionType;
import com.ssafy.anvi.web.domain.detection.type.VerdictFilter;
import com.ssafy.anvi.web.domain.exam.entity.Exam;
import com.ssafy.anvi.web.domain.exam.repository.ExamRepository;
import com.ssafy.anvi.web.domain.examinee.entity.Examinee;
import com.ssafy.anvi.web.domain.examinee.repository.ExamineeRepository;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import com.ssafy.anvi.web.global.s3.S3ImageUrlSigner;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DetectionLogService {

    private final DetectionLogRepository detectionLogRepository;
    private final DetectionLogStatusRepository detectionLogStatusRepository;
    private final ExamRepository examRepository;
    private final ExamineeRepository examineeRepository;
    private final S3ImageUrlSigner s3ImageUrlSigner;

    /**
     * 감지 로그 목록 — examineeId / examId / detectionType / verdictFilter nullable 필터.
     * 둘 다 null 이면 보안상 거절(DETECTION_FILTER_REQUIRED) — 모든 시험 로그가 노출되는 것을 방지한다.
     * 정렬은 detected_at DESC 고정 (최신순). 권한은 자원 단위(examId/examineeId)로 검증한다.
     * verdictRaw 는 "pending"/"confirmed"/"falsePositive" (case-insensitive). 알 수 없는 값은 COMMON-002.
     */
    public DetectionLogResponseDto.LogList list(Integer proctorId,
                                                Integer examineeId, Integer examId,
                                                String detectionTypeRaw, String verdictRaw,
                                                int page, int size) {
        if (examineeId == null && examId == null) {
            throw new BusinessException(ErrorCode.DETECTION_FILTER_REQUIRED);
        }
        if (examId != null) loadExamOwned(proctorId, examId);
        if (examineeId != null) loadExamineeOwned(proctorId, examineeId);

        DetectionType type = parseDetectionType(detectionTypeRaw);
        VerdictFilter verdict = parseVerdictFilter(verdictRaw);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "detected_at"));
        String typeName = (type == null) ? null : type.name();
        String verdictName = (verdict == null) ? null : verdict.name();
        Page<DetectionLog> result = detectionLogRepository.findByFilters(
                examineeId, examId, typeName, verdictName, pageable);
        List<DetectionLogResponseDto.LogInfo> logs = result.getContent().stream()
                .map(log -> DetectionLogResponseDto.LogInfo.from(log, resolveImageUrl(log.getImageUrl())))
                .toList();
        return DetectionLogResponseDto.LogList.builder()
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .isLast(result.isLast())
                .logs(logs)
                .build();
    }

    /**
     * 감지 로그 상세 조회.
     * 소유권 검증 후 rawInference JSONB 까지 포함한 상세 정보를 반환한다.
     */
    public DetectionLogResponseDto.Detail detail(Integer proctorId, Integer logId) {
        DetectionLog log = loadDetectionLogOwned(proctorId, logId);
        return DetectionLogResponseDto.Detail.from(log, resolveImageUrl(log.getImageUrl()));
    }

    /**
     * 감독관 최종 판정.
     * verdict 갱신 + detection_log_status 이력 INSERT를 같은 트랜잭션에서 수행.
     * 정정 허용 (CONFIRMED ↔ FALSE_POSITIVE) — 감독관 실수 정정 시나리오 대응. 동일 verdict 재판정은 no-op.
     *
     * FSM 가드 미강제 — verdict 가 SoT, status 는 append-only audit log.
     * 최신 status 를 조회해 canTransitionTo 검증하지 않는다 (SELECT 비용 ↑ vs 보호 가치 낮음).
     */
    @Transactional
    public DetectionLogResponseDto.VerdictUpdated updateVerdict(
            Integer proctorId, Integer logId, DetectionLogRequestDto.UpdateVerdict request) {

        DetectionLog detectionLog = loadDetectionLogOwned(proctorId, logId);
        boolean newVerdict = request.getVerdict();

        // 동일 verdict 로의 재판정은 이력 INSERT 안 함 (운영 노이즈 회피)
        if (Objects.equals(detectionLog.getVerdict(), newVerdict)) {
            return DetectionLogResponseDto.VerdictUpdated.from(detectionLog);
        }

        detectionLog.markVerdict(newVerdict);
        DetectionLogStatusCode targetCode = newVerdict
                ? DetectionLogStatusCode.CONFIRMED
                : DetectionLogStatusCode.FALSE_POSITIVE;
        detectionLogStatusRepository.save(DetectionLogStatus.of(detectionLog, targetCode.dbCode()));

        return DetectionLogResponseDto.VerdictUpdated.from(detectionLog);
    }

    /**
     * 감지 로그 리뷰 상태 이력 조회.
     * 최신순으로 상태 변경 이력을 반환한다. code 는 DB raw 값(`DET_PND`/`DET_CFM`/`DET_FPS`) 그대로 노출.
     */
    public DetectionLogResponseDto.StatusHistory statusHistory(Integer proctorId, Integer logId) {
        DetectionLog detectionLog = loadDetectionLogOwned(proctorId, logId);
        List<DetectionLogResponseDto.StatusHistoryItem> items = detectionLogStatusRepository
                .findByDetectionLogIdOrderByChangedAtDescIdDesc(detectionLog.getId()).stream()
                .map(DetectionLogResponseDto.StatusHistoryItem::from)
                .toList();
        return DetectionLogResponseDto.StatusHistory.of(items);
    }

    // ==================================================================== helpers

    /**
     * 시험 조회 + 소유권 검증.
     */
    private Exam loadExamOwned(Integer proctorId, Integer examId) {
        Exam exam = examRepository.findByIdAndDeletedFalse(examId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXAM_NOT_FOUND));
        if (!Objects.equals(exam.getProctor().getId(), proctorId)) {
            throw new BusinessException(ErrorCode.EXAM_NOT_FOUND);
        }
        return exam;
    }

    /**
     * 응시자 조회 + 소유권 검증 (examinee → exam → proctor 체인).
     */
    private Examinee loadExamineeOwned(Integer proctorId, Integer examineeId) {
        Examinee examinee = examineeRepository.findByIdAndDeletedFalse(examineeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXAMINEE_NOT_FOUND));
        if (!Objects.equals(examinee.getExam().getProctor().getId(), proctorId)) {
            throw new BusinessException(ErrorCode.EXAMINEE_NOT_FOUND);
        }
        return examinee;
    }

    /**
     * 감지 로그 조회 + 소유권 검증 (detectionLog → examinee → exam → proctor 3단계 체인).
     */
    private DetectionLog loadDetectionLogOwned(Integer proctorId, Integer logId) {
        DetectionLog detectionLog = detectionLogRepository.findByIdAndDeletedFalse(logId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DETECTION_NOT_FOUND));
        Integer ownerProctorId = detectionLog.getExaminee().getExam().getProctor().getId();
        if (!Objects.equals(ownerProctorId, proctorId)) {
            throw new BusinessException(ErrorCode.DETECTION_NOT_FOUND);
        }
        return detectionLog;
    }

    private String resolveImageUrl(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        return s3ImageUrlSigner.presignGetUrl(key).orElse(null);
    }

    /**
     * detectionType 쿼리 파라미터 → enum 매핑.
     * null/blank → null (필터 미적용), 알 수 없는 값 → COMMON_INVALID_INPUT_VALUE.
     */
    private DetectionType parseDetectionType(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return DetectionType.valueOf(raw.trim());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE);
        }
    }

    /**
     * verdict 쿼리 파라미터 → VerdictFilter enum 매핑.
     * null/blank → null (필터 미적용), 알 수 없는 값 → COMMON_INVALID_INPUT_VALUE.
     * 허용 값(case-insensitive): "pending" / "confirmed" / "falsePositive".
     */
    private VerdictFilter parseVerdictFilter(String raw) {
        if (raw == null || raw.isBlank()) return null;
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "pending"        -> VerdictFilter.PENDING;
            case "confirmed"      -> VerdictFilter.CONFIRMED;
            case "falsepositive"  -> VerdictFilter.FALSE_POSITIVE;
            default -> throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE);
        };
    }
}
