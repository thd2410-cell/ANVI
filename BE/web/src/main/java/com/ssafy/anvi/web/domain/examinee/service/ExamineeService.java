package com.ssafy.anvi.web.domain.examinee.service;

import com.ssafy.anvi.web.domain.detection.repository.DetectionLogRepository;
import com.ssafy.anvi.web.domain.detection.type.DetectionType;
import com.ssafy.anvi.web.domain.device.dto.DeviceResponseDto;
import com.ssafy.anvi.web.domain.device.service.DeviceService;
import com.ssafy.anvi.web.domain.precheck.dto.PrecheckResponseDto;
import com.ssafy.anvi.web.domain.precheck.service.PrecheckService;
import com.ssafy.anvi.web.domain.exam.entity.Exam;
import com.ssafy.anvi.web.domain.exam.entity.ExamStatus;
import com.ssafy.anvi.web.domain.exam.repository.ExamRepository;
import com.ssafy.anvi.web.domain.exam.repository.ExamStatusRepository;
import com.ssafy.anvi.web.domain.exam.type.ExamStatusCode;
import com.ssafy.anvi.web.domain.examinee.dto.ExamineeRequestDto;
import com.ssafy.anvi.web.domain.examinee.dto.ExamineeResponseDto;
import com.ssafy.anvi.web.domain.examinee.entity.Examinee;
import com.ssafy.anvi.web.domain.examinee.entity.ExamineeStatus;
import com.ssafy.anvi.web.domain.examinee.repository.ExamineeRepository;
import com.ssafy.anvi.web.domain.examinee.repository.ExamineeStatusRepository;
import com.ssafy.anvi.web.domain.examinee.type.ExamineeStatusCode;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import com.ssafy.anvi.web.global.mail.ExamineePinMail;
import com.ssafy.anvi.web.global.mail.MailDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExamineeService {

    private final ExamineeRepository examineeRepository;
    private final ExamineeStatusRepository examineeStatusRepository;
    private final ExamRepository examRepository;
    private final ExamStatusRepository examStatusRepository;
    private final DetectionLogRepository detectionLogRepository;
    private final DeviceService deviceService;
    private final PrecheckService precheckService;
    private final PinGenerator pinGenerator;
    private final MailDispatcher mailDispatcher;

    /**
     * self-proxy 주입 — bulkRegister 가 self.registerOneIsolated 를 호출해야
     * Spring AOP 가 @Transactional(REQUIRES_NEW) 를 적용한다 (자기-호출이면 propagation 무시됨).
     * @Lazy 로 순환 참조 회피.
     */
    @Lazy
    @Autowired
    private ExamineeService self;

    @Value("${anvi.base-url}")
    private String baseUrl;

    /** 시험이 종료/취소 상태이면 응시자 등록 불가. */
    private static final Set<ExamStatusCode> NON_REGISTRABLE = Set.of(
            ExamStatusCode.COMPLETED, ExamStatusCode.CANCELLED
    );

    /**
     * 응시자 등록 (단건 endpoint).
     * 소유권 검증 후 doRegisterCore 로 위임. 자체 트랜잭션(REQUIRED).
     */
    @Transactional
    public ExamineeResponseDto.Created register(Integer proctorId, Integer examId,
                                                ExamineeRequestDto.Register request) {
        Exam exam = loadExamOwned(proctorId, examId);
        Examinee saved = doRegisterCore(exam, request);
        return ExamineeResponseDto.Created.from(saved);
    }

    /**
     * 응시자 한 명을 별도 트랜잭션으로 등록 — bulkRegister 가 self.registerOneIsolated 로 호출.
     * REQUIRES_NEW 라 호출자(시험 생성 트랜잭션 또는 facade) 와 분리되어, 한 명이 실패해도 다른 응시자에 영향 없음.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Examinee registerOneIsolated(Exam exam, ExamineeRequestDto.Register request) {
        return doRegisterCore(exam, request);
    }

    /**
     * 응시자 일괄 등록.
     * 시험은 호출 시점에 이미 commit 된 상태이며, 각 응시자를 self.registerOneIsolated(REQUIRES_NEW) 로 별도 트랜잭션 등록한다.
     * 한 명이 실패해도 그 한 명만 롤백되며 다른 응시자에 영향 없음. 결과는 successes / failures 로 분리되어 반환된다.
     * requests 가 null/빈 리스트면 즉시 empty 결과 반환.
     */
    public ExamineeBulkResult bulkRegister(Exam exam, List<ExamineeRequestDto.Register> requests) {
        if (requests == null || requests.isEmpty()) return ExamineeBulkResult.empty();

        ExamineeBulkResult.Builder builder = ExamineeBulkResult.builder();
        for (int i = 0; i < requests.size(); i++) {
            ExamineeRequestDto.Register req = requests.get(i);
            try {
                Examinee saved = self.registerOneIsolated(exam, req);
                builder.addSuccess(saved);
            } catch (BusinessException e) {
                builder.addFailure(ExamineeBulkResult.FailureItem.of(
                        i, req.getName(), req.getEmail(), e.getErrorCode()));
            } catch (Exception e) {
                // 비-비즈니스 예외 — 로그 + INTERNAL_SERVER_ERROR 로 응답
                log.error("[examinee] bulk register unexpected failure index={} email={}",
                        i, req.getEmail(), e);
                builder.addFailure(ExamineeBulkResult.FailureItem.of(
                        i, req.getName(), req.getEmail(), ErrorCode.INTERNAL_SERVER_ERROR));
            }
        }
        return builder.build();
    }

    /**
     * 단건 등록 코어 로직. register / registerOneIsolated 가 공유.
     * 호출자의 트랜잭션 컨텍스트 안에서 동작 (private 메서드는 자체 트랜잭션을 시작하지 않음).
     */
    private Examinee doRegisterCore(Exam exam, ExamineeRequestDto.Register request) {
        ensureExamRegistrable(exam.getId());
        ensureCapacity(exam);

        String normalizedEmail = normalizeEmail(request.getEmail());
        ensureEmailNotDuplicated(exam.getId(), normalizedEmail);

        String pin = pinGenerator.generateUniqueWithinExam(exam.getId());
        Examinee saved = examineeRepository.save(Examinee.builder()
                .exam(exam)
                .name(request.getName())
                .email(normalizedEmail)
                .pinCode(pin)
                .build());

        examineeStatusRepository.save(ExamineeStatus.of(saved, ExamineeStatusCode.REGISTERED.dbCode()));

        sendPinAfterCommit(saved, pin);
        return saved;
    }

    /**
     * 응시자 수정.
     * 소유권 검증 후 null 이 아닌 필드만 반영한다.
     * 이메일은 register() 와 동일하게 정규화 후 저장. 실제로 변경되는 경우만 같은 시험 내 중복 검사를 수행하고,
     * 커밋 후 기존 PIN 을 새 이메일로 재발송한다.
     */
    @Transactional
    public ExamineeResponseDto.Updated update(Integer proctorId, Integer examineeId,
                                              ExamineeRequestDto.Update request) {
        Examinee examinee = loadExamineeOwned(proctorId, examineeId);
        Exam exam = examinee.getExam();

        String normalizedEmail = normalizeEmail(request.getEmail());
        // null(이메일 미변경) 또는 정규화 후 기존 값과 동일(실질적 변경 없음) → 자기 자신 매칭으로 인한 false-positive 회피
        boolean emailChanged = normalizedEmail != null && !normalizedEmail.equals(examinee.getEmail());
        if (emailChanged) {
            ensureEmailNotDuplicated(exam.getId(), normalizedEmail);
        }

        examinee.updateInfo(request.getName(), normalizedEmail);

        if (emailChanged) {
            // 잘못된 이메일로 등록된 케이스 복구 — 기존 PIN 그대로 새 주소로 재발송 (재생성 X)
            sendPinAfterCommit(examinee, examinee.getPinCode());
        }
        return ExamineeResponseDto.Updated.from(examinee);
    }

    /**
     * PIN 코드 재발급.
     * 새 6자리 PIN 으로 교체한 뒤 트랜잭션 커밋 후 안내 메일을 재발송한다.
     */
    @Transactional
    public ExamineeResponseDto.PinReissued reissuePin(Integer proctorId, Integer examineeId) {
        Examinee examinee = loadExamineeOwned(proctorId, examineeId);
        Exam exam = examinee.getExam();
        String newPin = pinGenerator.generateUniqueWithinExam(exam.getId());
        examinee.replacePin(newPin);

        sendPinAfterCommit(examinee, newPin);

        return ExamineeResponseDto.PinReissued.of(examinee, newPin);
    }

    /**
     * 시험별 응시자 목록 + 응시자별 감지 통계 batch.
     * 감지 통계는 페이지의 응시자 IDs 에 대해 group-by 1회로 batch 집계 — N+1 회피.
     */
    public ExamineeResponseDto.ExamineeList list(Integer proctorId, Integer examId,
                                                 int page, int size) {
        loadExamOwned(proctorId, examId);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "createdAt"));
        Page<Examinee> result = examineeRepository.findByExamIdAndDeletedFalse(examId, pageable);

        List<Integer> examineeIds = result.getContent().stream().map(Examinee::getId).toList();
        Map<Integer, String> latest = fetchLatestStatusCodes(examineeIds);
        Map<Integer, ExamineeResponseDto.DetectionTypeCount> statsMap =
                aggregateByExamineeIds(examineeIds);
        Map<Integer, Boolean> precheckDoneMap =
                precheckService.resolvePrecheckDoneByExamineeIds(examineeIds);

        List<ExamineeResponseDto.ExamineeInfo> items = result.getContent().stream()
                .map(e -> ExamineeResponseDto.ExamineeInfo.from(
                        e,
                        toResponseStatus(latest.get(e.getId())),
                        precheckDoneMap.getOrDefault(e.getId(), false),
                        statsMap.getOrDefault(e.getId(), ExamineeResponseDto.DetectionTypeCount.zero())
                ))
                .toList();
        return ExamineeResponseDto.ExamineeList.from(result, items);
    }

    /**
     * 응시자 상세 대시보드.
     * 헤더/통계/시나리오 분포 영역의 모든 데이터를 한 번에 집계해 반환한다.
     * 감지 타임라인 본체는 별도 endpoint(detection-log) 호출 유지.
     */
    public ExamineeResponseDto.Dashboard dashboard(Integer proctorId, Integer examineeId) {
        Examinee examinee = loadExamineeOwned(proctorId, examineeId);
        Exam exam = examinee.getExam();

        // 첫 접속 시각
        LocalDateTime connectedAt = examineeStatusRepository
                .findFirstByExamineeIdAndCodeOrderByChangedAtAsc(
                        examinee.getId(), ExamineeStatusCode.CONNECTED.dbCode())
                .map(ExamineeStatus::getChangedAt)
                .orElse(null);

        // 시험 현재 상태 (최신 exam_status, 없으면 SCHEDULED 디폴트)
        String examCurrentStatus = examStatusRepository
                .findTopByExamIdOrderByChangedAtDescIdDesc(exam.getId())
                .map(s -> ExamStatusCode.tryFromDbCode(s.getCode())
                        .map(ExamStatusCode::responseValue)
                        .orElse(s.getCode()))
                .orElse(ExamStatusCode.SCHEDULED.responseValue());

        // 응시자 현재 상태
        String examineeCurrentStatus = currentStatusValue(examinee.getId());

        // 통계 3종
        ExamineeResponseDto.DetectionTypeCount byType =
                aggregateDetectionTypeCounts(examinee.getId());
        ExamineeResponseDto.VerdictCount byVerdict =
                aggregateVerdictCounts(examinee.getId());
        List<ExamineeResponseDto.VlmScenarioCount> byScenario =
                aggregateVlmScenarioCounts(examinee.getId());
        long total = byType.total();

        // device 연결 상태 (없거나 이력 0건이면 null)
        String deviceConnectionStatus = deviceService.resolveDeviceConnectionStatus(examinee.getId());

        ExamineeResponseDto.ExamineeSnapshot examineeSnapshot =
                ExamineeResponseDto.ExamineeSnapshot.of(
                        examinee, examineeCurrentStatus, connectedAt, deviceConnectionStatus);
        ExamineeResponseDto.ExamSnapshot examSnapshot =
                ExamineeResponseDto.ExamSnapshot.of(exam, examCurrentStatus);
        ExamineeResponseDto.DetectionStats stats =
                ExamineeResponseDto.DetectionStats.of(total, byType, byVerdict, byScenario);

        return ExamineeResponseDto.Dashboard.of(examineeSnapshot, examSnapshot, stats);
    }

    /**
     * 응시자 상세 조회.
     * 소유권을 검증한 뒤 최신 상태와 device/precheck 정보를 함께 반환한다.
     * - device가 없으면 device = null
     * - device는 있는데 precheck가 없으면 precheck = null
     * - device가 없으면 precheck도 자동으로 null
     */
    public ExamineeResponseDto.Detail detail(Integer proctorId, Integer examineeId) {
        Examinee examinee = loadExamineeOwned(proctorId, examineeId);
        String currentStatus = currentStatusValue(examinee.getId());
        ExamineeResponseDto.DeviceInfo device = mapToExamineeDeviceInfo(
                deviceService.resolveDeviceInfoOrNull(examinee.getId())
        );
        ExamineeResponseDto.PrecheckInfo precheck = mapToExamineePrecheckInfo(
                precheckService.resolvePrecheckOrNull(examinee.getId())
        );
        return ExamineeResponseDto.Detail.from(examinee, currentStatus, device, precheck);
    }

    /**
     * device 도메인 DTO → 응시자 도메인 DTO 매핑.
     * 도메인 결합도 회피 위해 매핑 1단계 유지.
     */
    private ExamineeResponseDto.DeviceInfo mapToExamineeDeviceInfo(DeviceResponseDto.Info src) {
        if (src == null) return null;
        return ExamineeResponseDto.DeviceInfo.builder()
                .deviceModel(src.getDeviceModel())
                .osVersion(src.getOsVersion())
                .appVersion(src.getAppVersion())
                .aiDelegate(src.getAiDelegate() == null ? null : src.getAiDelegate().name())
                .deviceInfo(src.getDeviceInfo())
                .lastHeartbeat(src.getLastHeartbeat())
                .build();
    }

    /**
     * precheck 도메인 DTO → 응시자 도메인 DTO 매핑.
     * 도메인 결합도 회피 위해 매핑 1단계 유지. deviceId/deviceStatus/completedAt은 응시자 응답에 미노출.
     */
    private ExamineeResponseDto.PrecheckInfo mapToExamineePrecheckInfo(PrecheckResponseDto.Result src) {
        if (src == null) return null;
        return ExamineeResponseDto.PrecheckInfo.builder()
                .identityVerified(src.getIdentityVerified())
                .environmentVerified(src.getEnvironmentVerified())
                .cameraPositionVerified(src.getCameraPositionVerified())
                .batteryOptimizationOff(src.getBatteryOptimizationOff())
                .allPassed(src.getAllPassed())
                .build();
    }

    /**
     * 응시자 삭제.
     */
    @Transactional
    public ExamineeResponseDto.Message delete(Integer proctorId, Integer examineeId) {
        Examinee examinee = loadExamineeOwned(proctorId, examineeId);
        examinee.delete();
        return ExamineeResponseDto.Message.of("응시자가 삭제되었습니다.");
    }

    /**
     * 응시자 상태 이력 조회.
     * 최신순으로 상태 변경 이력을 반환한다. code 는 DB raw 값 그대로 노출.
     */
    public ExamineeResponseDto.StatusHistory statusHistory(Integer proctorId, Integer examineeId) {
        Examinee examinee = loadExamineeOwned(proctorId, examineeId);
        List<ExamineeResponseDto.StatusHistoryItem> items = examineeStatusRepository
                .findByExamineeIdOrderByChangedAtDescIdDesc(examinee.getId()).stream()
                .map(ExamineeResponseDto.StatusHistoryItem::from)
                .toList();
        return ExamineeResponseDto.StatusHistory.of(items);
    }

    // ==================================================================== helpers

    /**
     * 시험 조회 + 소유권 검증.
     * 시험이 존재하지 않거나 타 감독관 소유면 모두 EXAM_NOT_FOUND를 던진다.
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
     * 응시자 조회 + 소유권 검증.
     * 응시자가 존재하지 않거나 응시자의 시험이 타 감독관 소유면 모두 EXAMINEE_NOT_FOUND를 던진다.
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
     * 등록 가능 상태 검증.
     * 이력이 없으면 SCHEDULED 로 간주해 통과, COMPLETED/CANCELLED 면 EXAMINEE_EXAM_NOT_REGISTRABLE을 던진다.
     * fail-close: 알 수 없는 상태 코드는 통과시키지 않고 EXAM_INVALID_STATUS_CODE로 차단한다.
     */
    private void ensureExamRegistrable(Integer examId) {
        Optional<ExamStatus> latest = examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(examId);
        if (latest.isEmpty()) return;

        String rawCode = latest.get().getCode();
        Optional<ExamStatusCode> code = ExamStatusCode.tryFromDbCode(rawCode);
        if (code.isEmpty()) {
            log.warn("[exam_status] unknown code blocking examinee register. examId={} code={}", examId, rawCode);
            throw new BusinessException(ErrorCode.EXAM_INVALID_STATUS_CODE);
        }
        if (NON_REGISTRABLE.contains(code.get())) {
            throw new BusinessException(ErrorCode.EXAMINEE_EXAM_NOT_REGISTRABLE);
        }
    }

    /**
     * 정원 초과 검증 (단건 등록).
     * 현재 등록자 수가 maxExaminees 이상이면 EXAMINEE_EXAM_FULL을 던진다.
     * bulkRegister 의 partial-success 정책에서는 사전 일괄 검증 없이 각 응시자별로 이 메서드가 호출되어,
     * 정원이 차오르는 시점부터 후속 응시자가 EXAM_FULL 로 실패 처리된다.
     */
    private void ensureCapacity(Exam exam) {
        if (exam.getMaxExaminees() == null) return;
        long current = examineeRepository.countByExamIdAndDeletedFalse(exam.getId());
        if (current + 1 > exam.getMaxExaminees()) {
            throw new BusinessException(ErrorCode.EXAMINEE_EXAM_FULL);
        }
    }

    /**
     * 이메일 중복 검증.
     * 같은 시험에 같은 이메일이 이미 등록되어 있으면 EXAMINEE_DUPLICATE_EMAIL을 던진다.
     * 호출자는 normalizeEmail() 로 정규화한 값을 넘겨야 한다.
     */
    private void ensureEmailNotDuplicated(Integer examId, String normalizedEmail) {
        if (examineeRepository.existsByExamIdAndEmailAndDeletedFalse(examId, normalizedEmail)) {
            throw new BusinessException(ErrorCode.EXAMINEE_DUPLICATE_EMAIL);
        }
    }

    /**
     * 이메일 정규화 — trim + lowercase.
     * null 은 그대로 통과 (update() 의 optional 의미 보존). EmailVerificationService 의 normalize 와 동일 정책.
     */
    private static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * 현재 상태 value 문자열 조회.
     * 상태 이력이 없으면 기본값(REGISTERED)을 사용한다. 알 수 없는 코드는 raw 문자열을 그대로 노출.
     */
    private String currentStatusValue(Integer examineeId) {
        return examineeStatusRepository.findTopByExamineeIdOrderByChangedAtDescIdDesc(examineeId)
                .map(s -> toResponseStatus(s.getCode()))
                .orElse(ExamineeStatusCode.REGISTERED.responseValue());
    }

    /**
     * raw DB code → 응답 문자열 변환.
     * null(이력 0건)은 REGISTERED 디폴트, enum 매칭은 responseValue() 사용.
     * 알 수 없는 코드는 raw 문자열을 그대로 노출하고 log.warn으로 운영팀이 인지하게 한다 (정상값 위장 X).
     */
    private String toResponseStatus(String rawCode) {
        if (rawCode == null) {
            return ExamineeStatusCode.REGISTERED.responseValue();
        }
        Optional<ExamineeStatusCode> matched = ExamineeStatusCode.tryFromDbCode(rawCode);
        if (matched.isEmpty()) {
            log.warn("[examinee_status] unknown code: {}", rawCode);
            return rawCode;
        }
        return matched.get().responseValue();
    }

    /**
     * 목록 API 용.
     * examineeIds가 비어있으면 native query 우회(빈 Map 반환).
     */
    private Map<Integer, String> fetchLatestStatusCodes(List<Integer> examineeIds) {
        if (examineeIds.isEmpty()) return Map.of();
        Map<Integer, String> map = new HashMap<>();
        for (Object[] row : examineeStatusRepository.findLatestByExamineeIds(examineeIds)) {
            Integer id = ((Number) row[0]).intValue();
            String code = (String) row[1];
            map.put(id, code);
        }
        return map;
    }

    // ============================================================ detection 통계 집계 helpers

    /**
     * 응시자별 detection_type 카운트 집계 (단건). dashboard()용.
     * 결과를 CHEATING/SUSPICIOUS 두 필드 record 로 변환.
     */
    private ExamineeResponseDto.DetectionTypeCount aggregateDetectionTypeCounts(Integer examineeId) {
        long cheating = 0, suspicious = 0;
        for (Object[] row : detectionLogRepository.countByDetectionTypeForExaminee(examineeId)) {
            String typeName = (String) row[0];
            long count = ((Number) row[1]).longValue();
            if (DetectionType.CHEATING.name().equals(typeName))        cheating = count;
            else if (DetectionType.SUSPICIOUS.name().equals(typeName)) suspicious = count;
        }
        return ExamineeResponseDto.DetectionTypeCount.of(cheating, suspicious);
    }

    /**
     * 응시자별 verdict 카운트 집계 (PostgreSQL FILTER 결과 → record).
     * native query 가 단일 row (Object[3]) 또는 row 자체가 Object[] 인 List(1) 형태일 수 있어 두 케이스 모두 처리.
     */
    private ExamineeResponseDto.VerdictCount aggregateVerdictCounts(Integer examineeId) {
        Object raw = detectionLogRepository.countByVerdictForExaminee(examineeId);
        Object[] row = unwrapSingleRow(raw);
        long pending       = ((Number) row[0]).longValue();
        long confirmed     = ((Number) row[1]).longValue();
        long falsePositive = ((Number) row[2]).longValue();
        return ExamineeResponseDto.VerdictCount.of(pending, confirmed, falsePositive);
    }

    /**
     * Hibernate 가 single-row aggregate 결과를 Object[] 또는 Object[][] (List<Object[]>) 로 반환할 수 있어
     * 양쪽 케이스를 한 번에 흡수하는 헬퍼.
     */
    private static Object[] unwrapSingleRow(Object raw) {
        if (raw instanceof Object[] arr) {
            // arr 의 첫 원소가 다시 Object[] 면 [[..]] 한 번 더 풀어줌
            if (arr.length == 1 && arr[0] instanceof Object[] inner) {
                return inner;
            }
            return arr;
        }
        throw new IllegalStateException("expected Object[] aggregate row but got " + raw);
    }

    /**
     * 응시자별 vlm_scenario 카운트 집계 (count DESC). NULL 시나리오는 쿼리 단에서 제외.
     */
    private List<ExamineeResponseDto.VlmScenarioCount> aggregateVlmScenarioCounts(Integer examineeId) {
        List<ExamineeResponseDto.VlmScenarioCount> result = new ArrayList<>();
        for (Object[] row : detectionLogRepository.countByVlmScenarioForExaminee(examineeId)) {
            String code = (String) row[0];
            long count  = ((Number) row[1]).longValue();
            result.add(ExamineeResponseDto.VlmScenarioCount.of(code, count));
        }
        return result;
    }

    /**
     * 응시자 IDs 의 detection_type 카운트 batch 집계 — list()용.
     * 1번의 group-by SELECT 로 N+1 회피. 빈 리스트면 native query 우회.
     */
    private Map<Integer, ExamineeResponseDto.DetectionTypeCount> aggregateByExamineeIds(List<Integer> ids) {
        if (ids.isEmpty()) return Map.of();
        Map<Integer, long[]> raw = new HashMap<>();   // 0=cheating, 1=suspicious
        for (Object[] row : detectionLogRepository.countByExamineeIdsGroupByType(ids)) {
            Integer examineeId = ((Number) row[0]).intValue();
            String typeName    = (String) row[1];
            long count         = ((Number) row[2]).longValue();
            long[] arr = raw.computeIfAbsent(examineeId, k -> new long[]{0L, 0L});
            if (DetectionType.CHEATING.name().equals(typeName))        arr[0] = count;
            else if (DetectionType.SUSPICIOUS.name().equals(typeName)) arr[1] = count;
        }
        Map<Integer, ExamineeResponseDto.DetectionTypeCount> result = new HashMap<>();
        for (Map.Entry<Integer, long[]> e : raw.entrySet()) {
            long[] v = e.getValue();
            result.put(e.getKey(), ExamineeResponseDto.DetectionTypeCount.of(v[0], v[1]));
        }
        return result;
    }

    // ============================================================ mail (afterCommit)

    /**
     * PIN 메일 발송 예약.
     * 트랜잭션 커밋 성공 후 MailDispatcher로 위임 — dispatcher가 mailExecutor 풀에서 비동기 발송한다.
     * 메일 본문 정보는 호출 시점에 record로 박제하여 콜백에 캡처 — examinee/exam이 detach된 후에도 안전.
     * 발송 실패는 MailDispatcher가 swallow + log.error (PIN은 이미 DB에 있어 PIN 코드 재발급으로 수동 복구 가능).
     * 가드: 동기화가 비활성이면 즉시 dispatcher 호출 + log.warn으로 fallback.
     */
    private void sendPinAfterCommit(Examinee examinee, String pin) {
        Exam exam = examinee.getExam();
        ExamineePinMail mail = new ExamineePinMail(
                examinee.getEmail(),
                examinee.getName(),
                exam.getTitle(),
                exam.getDescription(),
                buildAccessUrl(exam.getAccessUrl()),
                exam.getAdmissionStartAt(),
                exam.getScheduledStart(),
                pin
        );
        String to = mail.to();
        Integer examId = exam.getId();

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            log.warn("[examinee] sendPinAfterCommit called outside @Transactional — dispatching immediately. to={} examId={}",
                    to, examId);
            mailDispatcher.dispatchExamineePin(mail);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                mailDispatcher.dispatchExamineePin(mail);
            }
        });
    }

    /**
     * 응시 진입 URL 조립.
     * trailing `/` 정규화 + `/exam/{token}` prefix (ExamResponseDto.toFullUrl 과 동일 정책).
     * token이 없으면 null을 반환하여 메일 본문에서 해당 섹션이 생략되도록 한다.
     */
    private String buildAccessUrl(String token) {
        if (token == null || token.isBlank()) return null;
        String normalized = (baseUrl != null && baseUrl.endsWith("/"))
                ? baseUrl.substring(0, baseUrl.length() - 1)
                : baseUrl;
        return normalized + "/exam/" + token;
    }
}
