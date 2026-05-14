package com.ssafy.anvi.web.domain.report.service;

import com.ssafy.anvi.web.domain.detection.entity.DetectionLog;
import com.ssafy.anvi.web.domain.detection.repository.DetectionLogRepository;
import com.ssafy.anvi.web.domain.detection.type.DetectionType;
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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class ReportReadServiceTest {

    @Mock private ExamRepository examRepository;
    @Mock private ExamStatusRepository examStatusRepository;
    @Mock private ExamineeRepository examineeRepository;
    @Mock private DetectionLogRepository detectionLogRepository;

    @InjectMocks
    private ReportReadService reportReadService;

    private static final Integer PROCTOR_ID = 1;
    private static final Integer OTHER_PROCTOR_ID = 99;
    private static final Integer EXAM_ID = 10;

    @Test
    @DisplayName("loadManualDispatchSnapshot: 완료 시험이면 entity 값을 snapshot으로 복사한다.")
    void loadManualDispatchSnapshot_Success() {
        Exam exam = examWithProctor(PROCTOR_ID);
        Examinee e1 = examineeRowOnly(101, exam);
        Examinee e2 = examineeRowOnly(102, exam);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(ExamStatus.of(exam, ExamStatusCode.COMPLETED.dbCode())));
        given(examineeRepository.findByExamIdAndDeletedFalse(EXAM_ID, Pageable.unpaged()))
                .willReturn(new PageImpl<>(List.of(e1, e2), Pageable.unpaged(), 2));

        ReportDispatchSnapshot snapshot = reportReadService.loadManualDispatchSnapshot(PROCTOR_ID, EXAM_ID);

        assertThat(snapshot.examId()).isEqualTo(EXAM_ID);
        assertThat(snapshot.examTitle()).isEqualTo("중간고사");
        assertThat(snapshot.proctorEmail()).isEqualTo("p1@s.com");
        assertThat(snapshot.examinees()).extracting(ReportDispatchSnapshot.ExamineeSnapshot::examineeId)
                .containsExactly(101, 102);
    }

    @Test
    @DisplayName("loadManualDispatchSnapshot: 타 감독관 시험이면 EXAM_NOT_FOUND.")
    void loadManualDispatchSnapshot_OtherProctor_ReturnsExamNotFound() {
        Exam exam = examWithProctor(OTHER_PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));

        assertThatThrownBy(() -> reportReadService.loadManualDispatchSnapshot(PROCTOR_ID, EXAM_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_NOT_FOUND);
    }

    @Test
    @DisplayName("loadManualDispatchSnapshot: 완료 상태가 아니면 REPORT_EXAM_NOT_COMPLETED.")
    void loadManualDispatchSnapshot_NotCompleted_ReturnsReport001() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(ExamStatus.of(exam, ExamStatusCode.IN_PROGRESS.dbCode())));

        assertThatThrownBy(() -> reportReadService.loadManualDispatchSnapshot(PROCTOR_ID, EXAM_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.REPORT_EXAM_NOT_COMPLETED);
    }

    @Test
    @DisplayName("findConfirmedDetectionsByExaminees: batch 조회 결과를 응시자 ID별 snapshot으로 그룹핑한다.")
    void findConfirmedDetectionsByExaminees_GroupsByExamineeId() {
        Exam exam = examWithProctor(PROCTOR_ID);
        Examinee e1 = examineeRowOnly(101, exam);
        Examinee e2 = examineeRowOnly(102, exam);
        given(detectionLogRepository
                .findByExamineeIdInAndVerdictTrueAndDeletedFalseOrderByExamineeIdAscDetectedAtAsc(List.of(101, 102)))
                .willReturn(List.of(detectionLogRow(1001, e1), detectionLogRow(1002, e2)));

        Map<Integer, List<ReportDispatchSnapshot.DetectionSnapshot>> result =
                reportReadService.findConfirmedDetectionsByExaminees(List.of(101, 102));

        assertThat(result).containsOnlyKeys(101, 102);
        assertThat(result.get(101)).singleElement()
                .satisfies(d -> {
                    assertThat(d.logId()).isEqualTo(1001);
                    assertThat(d.imageUrl()).isEqualTo("detections/img-1001.jpg");
                });
    }

    private static Exam examWithProctor(Integer proctorId) {
        Proctor proctor = Proctor.builder()
                .email("p" + proctorId + "@s.com")
                .password("$2a$10$xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx")
                .name("감독")
                .organization("SSAFY")
                .build();
        ReflectionTestUtils.setField(proctor, "id", proctorId);

        Exam exam = Exam.builder()
                .proctor(proctor)
                .title("중간고사")
                .scheduledStart(LocalDateTime.of(2026, 5, 1, 9, 0))
                .scheduledEnd(LocalDateTime.of(2026, 5, 1, 11, 0))
                .maxExaminees((short) 100)
                .build();
        ReflectionTestUtils.setField(exam, "id", EXAM_ID);
        return exam;
    }

    private static Examinee examineeRowOnly(Integer id, Exam exam) {
        Examinee e = Examinee.builder()
                .exam(exam)
                .name("응시자" + id)
                .email(id + "@s.com")
                .pinCode("000000")
                .build();
        ReflectionTestUtils.setField(e, "id", id);
        return e;
    }

    private static DetectionLog detectionLogRow(Integer id, Examinee examinee) {
        DetectionLog log = DetectionLog.builder()
                .examinee(examinee)
                .detectionType(DetectionType.CHEATING)
                .vlmResult("응시자가 스마트폰을 조작하고 있습니다.")
                .vlmScenario("PHN_001")
                .confidence(new BigDecimal("0.9345"))
                .imageUrl("detections/img-" + id + ".jpg")
                .detectedAt(LocalDateTime.of(2026, 5, 1, 10, 0))
                .build();
        ReflectionTestUtils.setField(log, "id", id);
        ReflectionTestUtils.setField(log, "verdict", Boolean.TRUE);
        return log;
    }
}
