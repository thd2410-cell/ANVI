package com.ssafy.anvi.web.domain.exam.service;

import com.ssafy.anvi.web.domain.exam.dto.ExamRequestDto;
import com.ssafy.anvi.web.domain.exam.dto.ExamResponseDto;
import com.ssafy.anvi.web.domain.exam.entity.Exam;
import com.ssafy.anvi.web.domain.exam.entity.ExamStatus;
import com.ssafy.anvi.web.domain.exam.event.ExamCompletedEvent;
import com.ssafy.anvi.web.domain.exam.type.ExamStatusCode;
import com.ssafy.anvi.web.domain.exam.repository.ExamRepository;
import com.ssafy.anvi.web.domain.exam.repository.ExamStatusRepository;
import com.ssafy.anvi.web.domain.detection.repository.DetectionLogRepository;
import com.ssafy.anvi.web.domain.detection.type.DetectionType;
import com.ssafy.anvi.web.domain.device.service.DeviceService;
import com.ssafy.anvi.web.domain.examinee.entity.Examinee;
import com.ssafy.anvi.web.domain.examinee.entity.ExamineeStatus;
import com.ssafy.anvi.web.domain.examinee.repository.ExamineeRepository;
import com.ssafy.anvi.web.domain.examinee.repository.ExamineeStatusRepository;
import com.ssafy.anvi.web.domain.examinee.service.ExamineeBulkResult;
import com.ssafy.anvi.web.domain.examinee.service.ExamineeService;
import com.ssafy.anvi.web.domain.examinee.type.ExamineeStatusCode;
import com.ssafy.anvi.web.domain.proctor.entity.Proctor;
import com.ssafy.anvi.web.domain.proctor.repository.ProctorRepository;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import com.ssafy.anvi.web.domain.exam.event.ExamStatusChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExamService {

    private final ExamRepository examRepository;
    private final ExamStatusRepository examStatusRepository;
    private final ProctorRepository proctorRepository;
    private final ExamineeRepository examineeRepository;
    private final ExamineeStatusRepository examineeStatusRepository;
    private final DetectionLogRepository detectionLogRepository;
    private final DeviceService deviceService;
    private final ExamineeService examineeService;
    private final ApplicationEventPublisher applicationEventPublisher;

    /**
     * self-proxy 주입 — facade createExam 이 self.createExamCore 를 호출해야
     * Spring AOP 가 @Transactional 을 적용한다 (자기-호출이면 propagation 무시됨).
     * @Lazy 로 순환 참조 회피.
     */
    @Lazy
    @Autowired
    private ExamService self;

    @Value("${anvi.base-url}")
    private String baseUrl;

    /**
     * 시험 생성 facade — 트랜잭션 분리 (partial-success 정책).
     * 1단계: 시험 + 초기 상태 이력을 자체 트랜잭션으로 commit (self.createExamCore).
     * 2단계: 응시자 일괄 등록 — 각 응시자는 REQUIRES_NEW 별도 트랜잭션. 일부 실패해도 시험은 살아있다.
     * 응답에는 성공한 응시자 + 실패한 항목(사유 포함) 이 모두 포함된다.
     */
    public ExamResponseDto.Created createExam(Integer proctorId, ExamRequestDto.Create request) {
        Exam saved = self.createExamCore(proctorId, request);
        ExamineeBulkResult bulk = examineeService.bulkRegister(saved, request.getExaminees());
        return ExamResponseDto.Created.from(saved, baseUrl, bulk);
    }

    /**
     * 시험 + 초기 상태 이력만 한 트랜잭션으로 저장.
     * facade(createExam) 가 응시자 등록을 시작하기 전에 시험이 commit 되어야 응시자 등록의 외래 키가 가시화된다.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Exam createExamCore(Integer proctorId, ExamRequestDto.Create request) {
        Proctor proctor = proctorRepository.findByIdAndDeletedFalse(proctorId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROCTOR_NOT_FOUND));

        validateSchedule(request.getScheduledStart(), request.getScheduledEnd());

        Exam exam = Exam.builder()
                .proctor(proctor)
                .title(request.getTitle())
                .description(request.getDescription())
                .accessUrl(UUID.randomUUID().toString())
                .admissionStartAt(request.getAdmissionStartAt())
                .scheduledStart(request.getScheduledStart())
                .scheduledEnd(request.getScheduledEnd())
                .durationMinutes(request.getDurationMinutes())
                .maxExaminees(request.getMaxExaminees())
                .build();
        Exam saved = examRepository.save(exam);
        examStatusRepository.save(ExamStatus.of(saved, ExamStatusCode.SCHEDULED.dbCode()));
        return saved;
    }

    /**
     * 달력 — 월 단위로 시험 존재 날짜 + 그 날의 우선순위 최고 상태를 반환한다.
     * 우선순위: IN_PROGRESS -> SCHEDULED -> COMPLETED -> CANCELLED
     */
    public ExamResponseDto.Calendar getCalendar(Integer proctorId, String yearMonth) {
        YearMonth ym = parseYearMonthOrThrow(yearMonth);
        LocalDateTime start = ym.atDay(1).atStartOfDay();
        LocalDateTime end = ym.plusMonths(1).atDay(1).atStartOfDay();

        List<Exam> exams = examRepository.findAllInMonth(proctorId, start, end);
        if (exams.isEmpty()) {
            return ExamResponseDto.Calendar.of(yearMonth, List.of());
        }

        Map<Integer, String> latest = fetchLatestStatusCodes(
                exams.stream().map(Exam::getId).toList()
        );

        // TreeMap 으로 date 오름차순 보장.
        Map<LocalDate, ExamStatusCode> byDate = new TreeMap<>();
        for (Exam e : exams) {
            LocalDate d = e.getScheduledStart().toLocalDate();
            ExamStatusCode s = ExamStatusCode.tryFromDbCode(latest.get(e.getId()))
                    .orElse(ExamStatusCode.SCHEDULED);
            byDate.merge(d, s, ExamService::higherPriority);
        }

        List<ExamResponseDto.CalendarItem> items = byDate.entrySet().stream()
                .map(en -> ExamResponseDto.CalendarItem.of(en.getKey(), en.getValue().responseValue()))
                .toList();
        return ExamResponseDto.Calendar.of(yearMonth, items);
    }

    /**
     * 당일 시험 — 선택 날짜의 시험을 offset paging 으로 반환. 정렬은 scheduledStart ASC 고정.
     */
    public ExamResponseDto.ExamList listByDate(Integer proctorId, LocalDate date, int page, int size) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "scheduledStart"));
        Page<Exam> result = examRepository.findByProctorIdAndDateRange(proctorId, start, end, pageable);
        return buildExamListResponse(result);
    }

    /**
     * 전체 시험 목록 (무한 스크롤) — status 그룹 필터 + cursor.
     * status 는 HTTP query 의 raw 문자열 목록 (예: "SCHEDULED", "IN_PROGRESS").
     * - null/빈 → 전체
     * - 알 수 없는 토큰 → EXAM_INVALID_STATUS_CODE
     * 정렬:
     *   - 예정 그룹(SCHEDULED/IN_PROGRESS) → scheduledStart ASC
     *   - 종료 그룹 / 미지정 → scheduledStart DESC
     */
    public ExamResponseDto.ExamCursorList listCursor(Integer proctorId,
                                                     List<String> rawStatuses,
                                                     String cursor,
                                                     int limit) {
        List<ExamStatusCode> statuses = parseStatuses(rawStatuses);
        boolean directionAsc = !statuses.isEmpty() && isPendingGroup(statuses);
        Cursor c = decodeCursor(cursor);
        List<String> codes = statuses.stream().map(ExamStatusCode::dbCode).toList();
        boolean filterEmpty = statuses.isEmpty();
        // Hibernate 가 빈 IN-list 를 만나지 않도록 placeholder 1개 채워둔다 (filterEmpty=true 면 SQL 단에서 무시).
        List<String> codesParam = filterEmpty ? List.of("__NONE__") : codes;

        List<Exam> rows = examRepository.findCursor(
                proctorId,
                codesParam,
                filterEmpty,
                c.ts(),
                c.id(),
                directionAsc,
                limit + 1
        );

        boolean hasNext = rows.size() > limit;
        List<Exam> pageRows = hasNext ? rows.subList(0, limit) : rows;

        Map<Integer, String> latest = fetchLatestStatusCodes(
                pageRows.stream().map(Exam::getId).toList()
        );
        Map<Integer, Integer> examineeCountByExamId = fetchExamineeCounts(
                pageRows.stream().map(Exam::getId).toList()
        );
        List<ExamResponseDto.ExamInfo> items = pageRows.stream()
                .map(e -> ExamResponseDto.ExamInfo.from(
                        e,
                        ExamStatusCode.tryFromDbCode(latest.get(e.getId()))
                                .orElse(ExamStatusCode.SCHEDULED).responseValue(),
                        examineeCountByExamId.getOrDefault(e.getId(), 0)))
                .toList();

        String nextCursor = null;
        if (hasNext && !pageRows.isEmpty()) {
            Exam last = pageRows.get(pageRows.size() - 1);
            nextCursor = encodeCursor(last.getScheduledStart(), last.getId());
        }
        return ExamResponseDto.ExamCursorList.of(items, nextCursor);
    }

    /**
     * 시험 상세 조회.
     * 소유권을 검증한 뒤 최신 상태 value와 함께 상세 정보를 반환한다.
     */
    public ExamResponseDto.Detail getExamDetail(Integer proctorId, Integer examId) {
        Exam exam = loadExamOwned(proctorId, examId);
        String value = currentStatusValue(exam.getId());
        return ExamResponseDto.Detail.from(exam, value, baseUrl);
    }

    /**
     * 시험 종합 대시보드.
     * 진행 중인 시험 관리 페이지 상단의 5개 카운트 박스 (전체/접속중/완료/결시/연결끊김) +
     * 감지 로그 통계(CHEATING/SUSPICIOUS, verdict별)를 한 번에 집계해 반환한다.
     * disconnected는 device 도메인의 DEV_DIS 응시자 수.
     */
    public ExamResponseDto.Dashboard dashboard(Integer proctorId, Integer examId) {
        Exam exam = loadExamOwned(proctorId, examId);

        String examCurrentStatus = currentStatusValue(exam.getId());
        ExamResponseDto.ExamSnapshot examSnapshot =
                ExamResponseDto.ExamSnapshot.of(exam, examCurrentStatus);

        ExamResponseDto.ExamineeCounts examineeCounts = aggregateExamineeCounts(exam.getId());
        ExamResponseDto.DetectionCounts detectionCounts = aggregateDetectionCounts(exam.getId());

        return ExamResponseDto.Dashboard.of(examSnapshot, examineeCounts, detectionCounts);
    }

    /**
     * 시험 수정.
     * 예정(EXM_SCH) 상태에서만 허용되며, 요청값이 null이 아닌 필드만 반영한다.
     */
    @Transactional
    public ExamResponseDto.Updated updateExam(Integer proctorId, Integer examId,
                                              ExamRequestDto.Update request) {
        Exam exam = loadExamOwned(proctorId, examId);
        ensureEditable(exam.getId());

        // start/end 둘 다 들어온 경우에만 새 값 쌍으로 검증. 한 쪽만 들어오면 기존 값과 조합해서 검증.
        LocalDateTime newStart = request.getScheduledStart() != null ? request.getScheduledStart() : exam.getScheduledStart();
        LocalDateTime newEnd   = request.getScheduledEnd()   != null ? request.getScheduledEnd()   : exam.getScheduledEnd();
        if (request.getScheduledStart() != null || request.getScheduledEnd() != null) {
            validateSchedule(newStart, newEnd);
        }

        LocalDateTime newAdmissionStart = request.getAdmissionStartAt() != null
                ? request.getAdmissionStartAt()
                : exam.getAdmissionStartAt();
        validateAdmissionSchedule(newAdmissionStart, newStart);

        exam.updateExamInfo(
                request.getTitle(),
                request.getDescription(),
                request.getAdmissionStartAt(),
                request.getScheduledStart(),
                request.getScheduledEnd(),
                request.getDurationMinutes(),
                request.getMaxExaminees()
        );

        return ExamResponseDto.Updated.from(exam);
    }

    /**
     * 시험 삭제.
     * 예정(EXM_SCH) 상태에서만 허용되며 BaseEntity.delete()로 논리 삭제 처리한다.
     */
    @Transactional
    public ExamResponseDto.Message deleteExam(Integer proctorId, Integer examId) {
        Exam exam = loadExamOwned(proctorId, examId);
        ensureEditable(exam.getId());

        exam.delete();
        return ExamResponseDto.Message.of("시험이 삭제되었습니다.");
    }

    /**
     * 시험 상태 변경.
     * 상태 코드 유효성 및 전이 규칙을 검증한 후 새로운 상태 이력을 추가한다.
     */
    @Transactional
    public ExamResponseDto.StatusChanged changeStatus(Integer proctorId, Integer examId,
                                                      ExamRequestDto.ChangeStatus request) {
        Exam exam = loadExamOwned(proctorId, examId);

        // toCode 형식 검증은 DTO @Pattern 이 1차로 막음. 여기서는 enum 매칭 = 의미 검증.
        ExamStatusCode target = ExamStatusCode.fromDbCode(request.getCode());
        ExamStatusCode current = examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(exam.getId())
                .map(s -> ExamStatusCode.fromDbCode(s.getCode()))
                .orElse(ExamStatusCode.SCHEDULED);

        if (!current.canTransitionTo(target)) {
            throw new BusinessException(ErrorCode.EXAM_INVALID_STATUS_TRANSITION);
        }

        ExamStatus saved = examStatusRepository.save(ExamStatus.of(exam, target.dbCode()));

        if(target == ExamStatusCode.COMPLETED) {
            finalizeExamineeStatuses(exam.getId());
        }

        // 상태 전이 이벤트 publish.
        // ExamStatusRedisPublishListener(AFTER_COMMIT)가 수신해 Redis 채널로 발행한다.
        // 트랜잭션 커밋 후에만 publish 되므로 롤백 시 false alert가 발생하지 않는다.
        applicationEventPublisher.publishEvent(new ExamStatusChangedEvent(exam.getId(), target));

        // EXM_CMP 전이 시 응시자별 PDF 리포트 일괄 발송 trigger.
        // listener(ReportService.onExamCompleted)는
        // @TransactionalEventListener(AFTER_COMMIT)라서 본 메서드의 트랜잭션이 커밋된 후에 실행됨.
        // 커밋 실패 시 발송도 안 일어남.
        if (target == ExamStatusCode.COMPLETED) {
            applicationEventPublisher.publishEvent(new ExamCompletedEvent(exam.getId()));
        }

        return ExamResponseDto.StatusChanged.from(saved);
    }

    /**
     * 시험 상태 이력 조회.
     * 최신순으로 상태 변경 이력을 반환한다.
     */
    public ExamResponseDto.StatusHistory getStatusHistory(Integer proctorId, Integer examId) {
        Exam exam = loadExamOwned(proctorId, examId);
        List<ExamResponseDto.StatusHistoryItem> items = examStatusRepository
                .findByExamIdOrderByChangedAtDescIdDesc(exam.getId()).stream()
                .map(ExamResponseDto.StatusHistoryItem::from)
                .toList();
        return ExamResponseDto.StatusHistory.of(items);
    }

    // ==================================================================== helpers

    /**
     * 시험 종료 시 시험에 속한 응시자 전체의 최종 상태를 일괄 insert
     *
     * - 최신 상태가 TKR_REG -> TKR_ABS (응시 안함 => 결석)
     * - 최신 상태가 TKR_CON -> TKR_CMP
     * - 이미 종료 상태 (TKR_ABS, TKR_CMP) -> skip
     *
     * findLatestByExamineeIDs 일괄 쿼리로 N+1 회피
     */
    private void finalizeExamineeStatuses(Integer examId) {
        List<Examinee> examinees = examineeRepository.findAllByExamIdAndDeletedFalse(examId);
        if(examinees.isEmpty()) return;

        List<Integer> examineeIds = examinees.stream()
                .map(Examinee::getId)
                .toList();

        // (examineeId, code) 매핑 - findLatestByExamineeIds 는 Object[] { examineeId, code ,changedAt } 반환
        Map<Integer, String> latestCodeByExamineeId = examineeStatusRepository
                .findLatestByExamineeIds(examineeIds).stream()
                .collect(Collectors.toMap(
                         row -> (Integer) row[0],
                        row -> (String) row[1]
                ));

        List<ExamineeStatus> newStatus = new ArrayList<>();
        for(Examinee examinee : examinees) {
            String currentCode = latestCodeByExamineeId.get(examinee.getId());
            if(currentCode == null) continue;

            String targetCode;
            if(ExamineeStatusCode.REGISTERED.dbCode().equals(currentCode)) {
                targetCode = ExamineeStatusCode.ABSENT.dbCode();
            } else if(ExamineeStatusCode.CONNECTED.dbCode().equals(currentCode)) {
                targetCode = ExamineeStatusCode.COMPLETED.dbCode();
            } else continue; // 이미 TKR_CMP 혹은 TKR_ABS 라면 스킵

            newStatus.add(ExamineeStatus.of(examinee, targetCode));
        }

        if(!newStatus.isEmpty()) examineeStatusRepository.saveAll(newStatus);
    }

    /**
     * 우선순위: IN_PROGRESS > SCHEDULED > COMPLETED > CANCELLED. 더 우선인 쪽을 반환.
     */
    private static final Map<ExamStatusCode, Integer> PRIORITY = Map.of(
            ExamStatusCode.IN_PROGRESS, 0,
            ExamStatusCode.SCHEDULED,   1,
            ExamStatusCode.COMPLETED,   2,
            ExamStatusCode.CANCELLED,   3
    );

    /**
     * 두 시험 상태 중 달력 표시 우선순위가 더 높은 상태를 반환한다.
     */
    private static ExamStatusCode higherPriority(ExamStatusCode a, ExamStatusCode b) {
        return PRIORITY.get(a) <= PRIORITY.get(b) ? a : b;
    }

    /**
     * "예정 그룹" 판정 — 모든 status 가 SCHEDULED 또는 IN_PROGRESS 면 true. 그 외 false (DESC).
     */
    private static boolean isPendingGroup(List<ExamStatusCode> statuses) {
        return statuses.stream().allMatch(s -> s == ExamStatusCode.SCHEDULED || s == ExamStatusCode.IN_PROGRESS);
    }

    /**
     * HTTP query 의 status 문자열 목록을 ExamStatusCode 로 매핑한다.
     * - null/빈 → 전체 (빈 List)
     * - 다중 값 (`?status=A&status=B`) 또는 comma 결합 (`?status=A,B`) 둘 다 허용
     * - 알 수 없는 토큰 → EXAM_INVALID_STATUS_CODE (EXAM-004)
     */
    private List<ExamStatusCode> parseStatuses(List<String> raw) {
        if (raw == null || raw.isEmpty()) return List.of();
        List<ExamStatusCode> result = new ArrayList<>();
        for (String item : raw) {
            if (item == null) continue;
            for (String token : item.split(",")) {
                String t = token.trim();
                if (t.isEmpty()) continue;
                try {
                    result.add(ExamStatusCode.valueOf(t));
                } catch (IllegalArgumentException ex) {
                    throw new BusinessException(ErrorCode.EXAM_INVALID_STATUS_CODE);
                }
            }
        }
        return result;
    }

    /**
     * Page<Exam> → ExamList 응답 생성. 당일 API 와 (보존된) 기존 페이지 API 가 공유.
     */
    private ExamResponseDto.ExamList buildExamListResponse(Page<Exam> page) {
        List<Integer> examIds = page.getContent().stream().map(Exam::getId).toList();
        Map<Integer, String> latestCodeByExamId = fetchLatestStatusCodes(
                examIds
        );
        Map<Integer, Integer> examineeCountByExamId = fetchExamineeCounts(examIds);
        List<ExamResponseDto.ExamInfo> items = page.getContent().stream()
                .map(exam -> {
                    ExamStatusCode status = ExamStatusCode
                            .tryFromDbCode(latestCodeByExamId.get(exam.getId()))
                            .orElse(ExamStatusCode.SCHEDULED);
                    int examineeCount = examineeCountByExamId.getOrDefault(exam.getId(), 0);
                    return ExamResponseDto.ExamInfo.from(exam, status.responseValue(), examineeCount);
                })
                .toList();
        return ExamResponseDto.ExamList.from(page, items);
    }

    /**
     * 목록 API용 시험별 응시자 수 batch 조회.
     */
    private Map<Integer, Integer> fetchExamineeCounts(List<Integer> examIds) {
        if (examIds.isEmpty()) return Map.of();
        Map<Integer, Integer> result = new HashMap<>();
        for (Object[] row : examineeRepository.countByExamIdsGroupByExamId(examIds)) {
            Integer examId = ((Number) row[0]).intValue();
            Integer count = ((Number) row[1]).intValue();
            result.put(examId, count);
        }
        return result;
    }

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
     * 수정/삭제 가능 상태 검증.
     * 현재 상태가 EXM_SCH가 아니면 EXAM_NOT_EDITABLE을 던진다.
     */
    private void ensureEditable(Integer examId) {
        ExamStatusCode current = examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(examId)
                .map(s -> ExamStatusCode.fromDbCode(s.getCode()))
                .orElse(ExamStatusCode.SCHEDULED);
        if (current != ExamStatusCode.SCHEDULED) {
            throw new BusinessException(ErrorCode.EXAM_NOT_EDITABLE);
        }
    }

    /**
     * 시험 시작/종료 시각 검증.
     * 시작 시각은 종료 시각보다 반드시 이전이어야 한다.
     */
    private void validateSchedule(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null || !start.isBefore(end)) {
            throw new BusinessException(ErrorCode.EXAM_INVALID_SCHEDULE);
        }
    }

    /**
     * 입장 허용 시작 시각 검증.
     * admissionStartAt 이 있을 때는 scheduledStart 보다 늦을 수 없다.
     */
    private void validateAdmissionSchedule(LocalDateTime admissionStartAt, LocalDateTime scheduledStart) {
        if (admissionStartAt != null && scheduledStart != null && admissionStartAt.isAfter(scheduledStart)) {
            throw new BusinessException(ErrorCode.EXAM_INVALID_SCHEDULE);
        }
    }

    /**
     * 현재 상태 value 문자열 조회.
     * 상태 이력이 없으면 기본값(EXM_SCH)을 사용한다.
     */
    private String currentStatusValue(Integer examId) {
        return examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(examId)
                .map(s -> ExamStatusCode.fromDbCode(s.getCode()))
                .orElse(ExamStatusCode.SCHEDULED)
                .responseValue();
    }

    /**
     * 목록 API 용.
     * examIds 가 비어있으면 native query 우회(빈 Map 반환).
     */
    private Map<Integer, String> fetchLatestStatusCodes(List<Integer> examIds) {
        if (examIds.isEmpty()) return Map.of();
        Map<Integer, String> map = new HashMap<>();
        for (Object[] row : examStatusRepository.findLatestByExamIds(examIds)) {
            Integer id = ((Number) row[0]).intValue();
            String code = (String) row[1];
            map.put(id, code);
        }
        return map;
    }

    /**
     * 시험의 응시자 상태별 카운트 집계.
     * - total은 examinee 테이블 단순 count
     * - 상태별 카운트는 examinee_status의 응시자별 최신 코드 group-by로 구한다
     * - disconnected는 device 도메인의 DEV_DIS 응시자 수
     */
    private ExamResponseDto.ExamineeCounts aggregateExamineeCounts(Integer examId) {
        long total = examineeRepository.countByExamIdAndDeletedFalse(examId);

        long registered = 0, connected = 0, completed = 0, absent = 0;
        for (Object[] row : examineeStatusRepository.countLatestStatusByExamId(examId)) {
            String code = (String) row[0];
            long count  = ((Number) row[1]).longValue();
            if (ExamineeStatusCode.REGISTERED.dbCode().equals(code))      registered = count;
            else if (ExamineeStatusCode.CONNECTED.dbCode().equals(code))  connected = count;
            else if (ExamineeStatusCode.COMPLETED.dbCode().equals(code))  completed = count;
            else if (ExamineeStatusCode.ABSENT.dbCode().equals(code))     absent = count;
        }
        long disconnected = deviceService.countDisconnectedByExamId(examId);
        return ExamResponseDto.ExamineeCounts.of(
                total, registered, connected, completed, absent, disconnected);
    }

    /**
     * 시험의 감지 로그 통계 집계.
     * detection_type 별 (CHEATING/SUSPICIOUS) + verdict 별 (PENDING/CONFIRMED/FALSE_POSITIVE) 카운트.
     */
    private ExamResponseDto.DetectionCounts aggregateDetectionCounts(Integer examId) {
        long cheating = 0, suspicious = 0;
        for (Object[] row : detectionLogRepository.countByDetectionTypeForExam(examId)) {
            String typeName = (String) row[0];
            long count = ((Number) row[1]).longValue();
            if (DetectionType.CHEATING.name().equals(typeName))        cheating = count;
            else if (DetectionType.SUSPICIOUS.name().equals(typeName)) suspicious = count;
        }

        Object raw = detectionLogRepository.countByVerdictForExam(examId);
        Object[] verdictRow = unwrapSingleRow(raw);
        long pending       = ((Number) verdictRow[0]).longValue();
        long confirmed     = ((Number) verdictRow[1]).longValue();
        long falsePositive = ((Number) verdictRow[2]).longValue();

        return ExamResponseDto.DetectionCounts.of(cheating, suspicious, pending, confirmed, falsePositive);
    }

    /**
     * Hibernate 가 single-row aggregate 결과를 Object[] 또는 Object[][] (List<Object[]>) 로 반환할 수 있어
     * 양쪽 케이스를 한 번에 흡수하는 헬퍼. ExamineeService 와 동일 패턴.
     */
    private static Object[] unwrapSingleRow(Object raw) {
        if (raw instanceof Object[] arr) {
            if (arr.length == 1 && arr[0] instanceof Object[] inner) {
                return inner;
            }
            return arr;
        }
        throw new IllegalStateException("expected Object[] aggregate row but got " + raw);
    }

    // ============================================================ cursor & yearMonth

    private record Cursor(LocalDateTime ts, Integer id) {}

    /**
     * Base64Url 인코딩된 "epochMilli:examId" 형식 cursor 디코드.
     * null/빈 값은 "첫 페이지" 신호. 변조/형식오류는 EXAM_INVALID_CURSOR.
     */
    private Cursor decodeCursor(String cursor) {
        if (cursor == null || cursor.isBlank()) return new Cursor(null, null);
        try {
            String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            String[] parts = raw.split(":");
            if (parts.length != 2) throw new IllegalArgumentException("cursor format");
            long epochMilli = Long.parseLong(parts[0]);
            int id = Integer.parseInt(parts[1]);
            LocalDateTime ts = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMilli), ZoneOffset.UTC);
            return new Cursor(ts, id);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.EXAM_INVALID_CURSOR);
        }
    }

    /**
     * 다음 페이지 cursor 인코딩.
     * 정렬 기준인 scheduledStart epochMilli와 examId를 Base64Url 문자열로 압축한다.
     */
    private String encodeCursor(LocalDateTime ts, Integer id) {
        long epoch = ts.toInstant(ZoneOffset.UTC).toEpochMilli();
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString((epoch + ":" + id).getBytes(StandardCharsets.UTF_8));
    }

    /**
     * "YYYY-MM" 파싱. 실패 시 EXAM_INVALID_YEAR_MONTH.
     * Controller @Pattern 이 형식 1차 검증을 하지만, service 단독 호출(테스트 등) 보호도 겸함.
     */
    private YearMonth parseYearMonthOrThrow(String s) {
        if (s == null) throw new BusinessException(ErrorCode.EXAM_INVALID_YEAR_MONTH);
        try {
            return YearMonth.parse(s);
        } catch (DateTimeParseException e) {
            throw new BusinessException(ErrorCode.EXAM_INVALID_YEAR_MONTH);
        }
    }
}
