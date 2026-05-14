package com.ssafy.anvi.web.domain.report.service;

import com.ssafy.anvi.web.domain.detection.entity.DetectionLog;
import com.ssafy.anvi.web.domain.detection.repository.DetectionLogRepository;
import com.ssafy.anvi.web.domain.exam.entity.Exam;
import com.ssafy.anvi.web.domain.exam.entity.ExamStatus;
import com.ssafy.anvi.web.domain.exam.repository.ExamRepository;
import com.ssafy.anvi.web.domain.exam.repository.ExamStatusRepository;
import com.ssafy.anvi.web.domain.exam.type.ExamStatusCode;
import com.ssafy.anvi.web.domain.examinee.entity.Examinee;
import com.ssafy.anvi.web.domain.examinee.repository.ExamineeRepository;
import com.ssafy.anvi.web.domain.proctor.entity.Proctor;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportReadService {

    private final ExamRepository examRepository;
    private final ExamStatusRepository examStatusRepository;
    private final ExamineeRepository examineeRepository;
    private final DetectionLogRepository detectionLogRepository;

    /**
     * 수동 발송용 DB snapshot 조회.
     */
    public ReportDispatchSnapshot loadManualDispatchSnapshot(Integer proctorId, Integer examId) {
        Exam exam = loadExamOwned(proctorId, examId);
        ensureCompleted(examId);

        List<Examinee> examinees = examineeRepository
                .findByExamIdAndDeletedFalse(examId, Pageable.unpaged())
                .getContent();
        if (examinees.isEmpty()) {
            throw new BusinessException(ErrorCode.REPORT_NO_EXAMINEES);
        }

        return toSnapshot(exam, examinees);
    }

    /**
     * 자동 발송용 DB snapshot 조회. 시험이 없으면 Optional.empty, 응시자가 없으면 빈 examinees snapshot 반환.
     */
    public Optional<ReportDispatchSnapshot> loadAutoDispatchSnapshot(Integer examId) {
        Optional<Exam> examOpt = examRepository.findByIdAndDeletedFalse(examId);
        if (examOpt.isEmpty()) {
            return Optional.empty();
        }

        List<Examinee> examinees = examineeRepository
                .findByExamIdAndDeletedFalse(examId, Pageable.unpaged())
                .getContent();
        return Optional.of(toSnapshot(examOpt.get(), examinees));
    }

    /**
     * 응시자 목록의 부정 확정 로그를 한 번에 조회해 응시자 ID별 snapshot으로 그룹핑.
     */
    public Map<Integer, List<ReportDispatchSnapshot.DetectionSnapshot>> findConfirmedDetectionsByExaminees(
            List<Integer> examineeIds
    ) {
        if (examineeIds.isEmpty()) return Map.of();

        List<DetectionLog> logs = detectionLogRepository
                .findByExamineeIdInAndVerdictTrueAndDeletedFalseOrderByExamineeIdAscDetectedAtAsc(examineeIds);

        Map<Integer, List<ReportDispatchSnapshot.DetectionSnapshot>> grouped = new HashMap<>();
        for (DetectionLog log : logs) {
            ReportDispatchSnapshot.DetectionSnapshot snapshot = toDetectionSnapshot(log);
            grouped.computeIfAbsent(snapshot.examineeId(), key -> new ArrayList<>()).add(snapshot);
        }
        return grouped;
    }

    /**
     * batch 조회 실패 시 기존 동작과 동일하게 응시자 1명 단위로 부정 확정 로그 조회.
     */
    public List<ReportDispatchSnapshot.DetectionSnapshot> findConfirmedDetectionsByExaminee(Integer examineeId) {
        return detectionLogRepository
                .findByExamineeIdAndVerdictTrueAndDeletedFalseOrderByDetectedAtAsc(examineeId)
                .stream()
                .map(this::toDetectionSnapshot)
                .toList();
    }

    private Exam loadExamOwned(Integer proctorId, Integer examId) {
        Exam exam = examRepository.findByIdAndDeletedFalse(examId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXAM_NOT_FOUND));
        if (!Objects.equals(exam.getProctor().getId(), proctorId)) {
            throw new BusinessException(ErrorCode.EXAM_NOT_FOUND);
        }
        return exam;
    }

    private void ensureCompleted(Integer examId) {
        String currentCode = examStatusRepository
                .findTopByExamIdOrderByChangedAtDescIdDesc(examId)
                .map(ExamStatus::getCode)
                .map(String::trim)
                .orElse(null);
        if (!ExamStatusCode.COMPLETED.dbCode().equals(currentCode)) {
            throw new BusinessException(ErrorCode.REPORT_EXAM_NOT_COMPLETED);
        }
    }

    private ReportDispatchSnapshot toSnapshot(Exam exam, List<Examinee> examinees) {
        Proctor proctor = exam.getProctor();
        return new ReportDispatchSnapshot(
                exam.getId(),
                exam.getTitle(),
                exam.getScheduledStart(),
                exam.getScheduledEnd(),
                proctor.getName(),
                proctor.getEmail(),
                proctor.getOrganization(),
                examinees.stream()
                        .map(this::toExamineeSnapshot)
                        .toList()
        );
    }

    private ReportDispatchSnapshot.ExamineeSnapshot toExamineeSnapshot(Examinee examinee) {
        return new ReportDispatchSnapshot.ExamineeSnapshot(
                examinee.getId(),
                examinee.getName(),
                examinee.getEmail()
        );
    }

    private ReportDispatchSnapshot.DetectionSnapshot toDetectionSnapshot(DetectionLog log) {
        return new ReportDispatchSnapshot.DetectionSnapshot(
                log.getExaminee().getId(),
                log.getId(),
                log.getVlmResult(),
                log.getImageUrl(),
                log.getDetectedAt()
        );
    }
}
