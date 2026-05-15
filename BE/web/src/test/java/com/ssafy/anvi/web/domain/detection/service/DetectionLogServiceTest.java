package com.ssafy.anvi.web.domain.detection.service;

import com.ssafy.anvi.web.domain.detection.dto.DetectionLogRequestDto;
import com.ssafy.anvi.web.domain.detection.dto.DetectionLogResponseDto;
import com.ssafy.anvi.web.domain.detection.entity.DetectionLog;
import com.ssafy.anvi.web.domain.detection.entity.DetectionLogStatus;
import com.ssafy.anvi.web.domain.detection.repository.DetectionLogRepository;
import com.ssafy.anvi.web.domain.detection.repository.DetectionLogStatusRepository;
import com.ssafy.anvi.web.domain.detection.type.DetectionLogStatusCode;
import com.ssafy.anvi.web.domain.detection.type.DetectionType;
import com.ssafy.anvi.web.domain.exam.entity.Exam;
import com.ssafy.anvi.web.domain.exam.repository.ExamRepository;
import com.ssafy.anvi.web.domain.examinee.entity.Examinee;
import com.ssafy.anvi.web.domain.examinee.repository.ExamineeRepository;
import com.ssafy.anvi.web.domain.proctor.entity.Proctor;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import com.ssafy.anvi.web.global.s3.S3ImageUrlSigner;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DetectionLogServiceTest {

    @Mock private DetectionLogRepository detectionLogRepository;
    @Mock private DetectionLogStatusRepository detectionLogStatusRepository;
    @Mock private ExamRepository examRepository;
    @Mock private ExamineeRepository examineeRepository;
    @Mock private S3ImageUrlSigner s3ImageUrlSigner;

    @InjectMocks
    private DetectionLogService detectionLogService;

    private static final Integer PROCTOR_ID = 1;
    private static final Integer OTHER_PROCTOR_ID = 99;
    private static final Integer EXAM_ID = 10;
    private static final Integer EXAMINEE_ID = 100;
    private static final Integer LOG_ID = 1000;
    private static final String IMAGE_KEY = "logs/1000/image.jpg";
    private static final String SIGNED_IMAGE_URL = "https://signed.example/image.jpg";

    // ============================================================ list

    @Test
    @DisplayName("list: examineeId / examId 둘 다 null 이면 DETECTION_FILTER_REQUIRED.")
    void list_BothFiltersNull_ThrowsFilterRequired() {
        assertThatThrownBy(() ->
                detectionLogService.list(PROCTOR_ID, null, null, null, null, 0, 20))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DETECTION_FILTER_REQUIRED);
        verify(detectionLogRepository, never()).findByFilters(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("list: examId 필터로 권한 OK 인 경우 결과 반환.")
    void list_WithExamId_OwnedByProctor_ReturnsPage() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        DetectionLog log = detectionLogWithProctor(PROCTOR_ID, "PHN_001");
        Page<DetectionLog> page = new PageImpl<>(List.of(log), Pageable.unpaged(), 1);
        given(detectionLogRepository.findByFilters(eq(null), eq(EXAM_ID), eq(null), eq(null), any()))
                .willReturn(page);
        given(s3ImageUrlSigner.presignGetUrl(IMAGE_KEY)).willReturn(Optional.of(SIGNED_IMAGE_URL));

        DetectionLogResponseDto.LogList result =
                detectionLogService.list(PROCTOR_ID, null, EXAM_ID, null, null, 0, 20);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getLogs()).hasSize(1);
        assertThat(result.getLogs().get(0).getVlmScenario()).isEqualTo("PHN_001");
        assertThat(result.getLogs().get(0).getImageUrl()).isEqualTo(SIGNED_IMAGE_URL);
    }

    @Test
    @DisplayName("list: 타 감독관 examId → EXAM_NOT_FOUND (loadExamOwned 가드).")
    void list_OtherProctorExamId_ThrowsExamNotFound() {
        Exam exam = examWithProctor(OTHER_PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));

        assertThatThrownBy(() ->
                detectionLogService.list(PROCTOR_ID, null, EXAM_ID, null, null, 0, 20))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_NOT_FOUND);
        verify(detectionLogRepository, never()).findByFilters(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("list: 타 감독관 examineeId → EXAMINEE_NOT_FOUND.")
    void list_OtherProctorExamineeId_ThrowsExamineeNotFound() {
        Examinee examinee = examineeWithProctor(OTHER_PROCTOR_ID);
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));

        assertThatThrownBy(() ->
                detectionLogService.list(PROCTOR_ID, EXAMINEE_ID, null, null, null, 0, 20))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAMINEE_NOT_FOUND);
    }

    @Test
    @DisplayName("list: detectionType 문자열 → enum 매핑 + 알 수 없는 값은 INVALID_INPUT_VALUE.")
    void list_UnknownDetectionType_ThrowsInvalidInput() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));

        assertThatThrownBy(() ->
                detectionLogService.list(PROCTOR_ID, null, EXAM_ID, "FOO", null, 0, 20))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_INPUT_VALUE);
    }

    @Test
    @DisplayName("list: verdict=pending → repository 호출에 'PENDING' 문자열 전달.")
    void list_VerdictPending_PassesPendingString() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        Page<DetectionLog> page = new PageImpl<>(List.of(), Pageable.unpaged(), 0);
        given(detectionLogRepository.findByFilters(eq(null), eq(EXAM_ID), eq(null), eq("PENDING"), any()))
                .willReturn(page);

        detectionLogService.list(PROCTOR_ID, null, EXAM_ID, null, "pending", 0, 20);

        verify(detectionLogRepository, times(1))
                .findByFilters(eq(null), eq(EXAM_ID), eq(null), eq("PENDING"), any());
    }

    @Test
    @DisplayName("list: verdict=falsePositive (case insensitive) → 'FALSE_POSITIVE' 문자열 전달.")
    void list_VerdictFalsePositive_CaseInsensitive_PassesFpsString() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        Page<DetectionLog> page = new PageImpl<>(List.of(), Pageable.unpaged(), 0);
        given(detectionLogRepository.findByFilters(eq(null), eq(EXAM_ID), eq(null), eq("FALSE_POSITIVE"), any()))
                .willReturn(page);

        detectionLogService.list(PROCTOR_ID, null, EXAM_ID, null, "FalsePositive", 0, 20);

        verify(detectionLogRepository, times(1))
                .findByFilters(eq(null), eq(EXAM_ID), eq(null), eq("FALSE_POSITIVE"), any());
    }

    @Test
    @DisplayName("list: verdict=null/blank → 필터 미적용 (null 전달).")
    void list_VerdictNullBlank_PassesNull() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        Page<DetectionLog> page = new PageImpl<>(List.of(), Pageable.unpaged(), 0);
        given(detectionLogRepository.findByFilters(eq(null), eq(EXAM_ID), eq(null), eq(null), any()))
                .willReturn(page);

        detectionLogService.list(PROCTOR_ID, null, EXAM_ID, null, "", 0, 20);

        verify(detectionLogRepository, times(1))
                .findByFilters(eq(null), eq(EXAM_ID), eq(null), eq(null), any());
    }

    @Test
    @DisplayName("list: 알 수 없는 verdict 문자열 → INVALID_INPUT_VALUE.")
    void list_UnknownVerdict_ThrowsInvalidInput() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));

        assertThatThrownBy(() ->
                detectionLogService.list(PROCTOR_ID, null, EXAM_ID, null, "foo", 0, 20))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_INPUT_VALUE);
    }

    // ============================================================ detail

    @Test
    @DisplayName("detail: 정상 조회 — rawInference 까지 응답에 포함.")
    void detail_Success() {
        DetectionLog log = detectionLogWithProctor(PROCTOR_ID, "PHN_001");
        ReflectionTestUtils.setField(log, "rawInference", "{\"a\":1}");
        given(detectionLogRepository.findByIdAndDeletedFalse(LOG_ID)).willReturn(Optional.of(log));
        given(s3ImageUrlSigner.presignGetUrl(IMAGE_KEY)).willReturn(Optional.of(SIGNED_IMAGE_URL));

        DetectionLogResponseDto.Detail result = detectionLogService.detail(PROCTOR_ID, LOG_ID);

        assertThat(result.getLogId()).isEqualTo(LOG_ID);
        assertThat(result.getRawInference()).isEqualTo("{\"a\":1}");
        assertThat(result.getImageUrl()).isEqualTo(SIGNED_IMAGE_URL);
    }

    @Test
    @DisplayName("detail: 미존재 → DETECTION_NOT_FOUND.")
    void detail_NotFound() {
        given(detectionLogRepository.findByIdAndDeletedFalse(LOG_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> detectionLogService.detail(PROCTOR_ID, LOG_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DETECTION_NOT_FOUND);
    }

    @Test
    @DisplayName("detail: 타 감독관 로그 → DETECTION_NOT_FOUND (resource ID enumeration 방지).")
    void detail_OtherProctor_ReturnsNotFoundForSecurity() {
        DetectionLog log = detectionLogWithProctor(OTHER_PROCTOR_ID, "PHN_001");
        given(detectionLogRepository.findByIdAndDeletedFalse(LOG_ID)).willReturn(Optional.of(log));

        assertThatThrownBy(() -> detectionLogService.detail(PROCTOR_ID, LOG_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DETECTION_NOT_FOUND);
    }

    // ============================================================ updateVerdict

    @Test
    @DisplayName("updateVerdict: PENDING(verdict=null) → CONFIRMED(true) — verdict 저장 + DET_CFM 이력 INSERT.")
    void updateVerdict_PendingToConfirmed() {
        DetectionLog log = detectionLogWithProctor(PROCTOR_ID, "PHN_001");
        given(detectionLogRepository.findByIdAndDeletedFalse(LOG_ID)).willReturn(Optional.of(log));

        DetectionLogRequestDto.UpdateVerdict req = updateVerdictReq(true);
        DetectionLogResponseDto.VerdictUpdated result =
                detectionLogService.updateVerdict(PROCTOR_ID, LOG_ID, req);

        assertThat(result.getVerdict()).isTrue();
        assertThat(log.getVerdict()).isTrue();
        ArgumentCaptor<DetectionLogStatus> captor = ArgumentCaptor.forClass(DetectionLogStatus.class);
        verify(detectionLogStatusRepository, times(1)).save(captor.capture());
        assertThat(captor.getValue().getCode()).isEqualTo(DetectionLogStatusCode.CONFIRMED.dbCode());
    }

    @Test
    @DisplayName("updateVerdict: PENDING → FALSE_POSITIVE(false) — verdict=false + DET_FPS 이력.")
    void updateVerdict_PendingToFalsePositive() {
        DetectionLog log = detectionLogWithProctor(PROCTOR_ID, "PHN_001");
        given(detectionLogRepository.findByIdAndDeletedFalse(LOG_ID)).willReturn(Optional.of(log));

        detectionLogService.updateVerdict(PROCTOR_ID, LOG_ID, updateVerdictReq(false));

        assertThat(log.getVerdict()).isFalse();
        ArgumentCaptor<DetectionLogStatus> captor = ArgumentCaptor.forClass(DetectionLogStatus.class);
        verify(detectionLogStatusRepository, times(1)).save(captor.capture());
        assertThat(captor.getValue().getCode()).isEqualTo(DetectionLogStatusCode.FALSE_POSITIVE.dbCode());
    }

    @Test
    @DisplayName("updateVerdict: CONFIRMED → FALSE_POSITIVE 정정 — verdict 변경 + 이력 새로 INSERT.")
    void updateVerdict_CorrectionAllowed() {
        DetectionLog log = detectionLogWithProctor(PROCTOR_ID, "PHN_001");
        log.markVerdict(true);   // 이미 CONFIRMED 상태
        given(detectionLogRepository.findByIdAndDeletedFalse(LOG_ID)).willReturn(Optional.of(log));

        detectionLogService.updateVerdict(PROCTOR_ID, LOG_ID, updateVerdictReq(false));

        assertThat(log.getVerdict()).isFalse();   // 정정됨
        verify(detectionLogStatusRepository, times(1)).save(any(DetectionLogStatus.class));
    }

    @Test
    @DisplayName("updateVerdict: 동일 verdict 재판정 → no-op (이력 INSERT 안 됨).")
    void updateVerdict_SameVerdict_NoOp() {
        DetectionLog log = detectionLogWithProctor(PROCTOR_ID, "PHN_001");
        log.markVerdict(true);   // 이미 true
        given(detectionLogRepository.findByIdAndDeletedFalse(LOG_ID)).willReturn(Optional.of(log));

        DetectionLogResponseDto.VerdictUpdated result =
                detectionLogService.updateVerdict(PROCTOR_ID, LOG_ID, updateVerdictReq(true));

        assertThat(result.getVerdict()).isTrue();
        verify(detectionLogStatusRepository, never()).save(any(DetectionLogStatus.class));
    }

    @Test
    @DisplayName("updateVerdict: 타 감독관 로그 → DETECTION_NOT_FOUND.")
    void updateVerdict_OtherProctor_ReturnsNotFound() {
        DetectionLog log = detectionLogWithProctor(OTHER_PROCTOR_ID, "PHN_001");
        given(detectionLogRepository.findByIdAndDeletedFalse(LOG_ID)).willReturn(Optional.of(log));

        assertThatThrownBy(() ->
                detectionLogService.updateVerdict(PROCTOR_ID, LOG_ID, updateVerdictReq(true)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DETECTION_NOT_FOUND);
        verify(detectionLogStatusRepository, never()).save(any(DetectionLogStatus.class));
    }

    // ============================================================ statusHistory

    @Test
    @DisplayName("statusHistory: 최신순 정렬된 상태 이력을 raw code 그대로 반환한다.")
    void statusHistory_RawCodes() {
        DetectionLog log = detectionLogWithProctor(PROCTOR_ID, "PHN_001");
        given(detectionLogRepository.findByIdAndDeletedFalse(LOG_ID)).willReturn(Optional.of(log));

        DetectionLogStatus s1 = DetectionLogStatus.of(log, DetectionLogStatusCode.CONFIRMED.dbCode());
        DetectionLogStatus s2 = DetectionLogStatus.of(log, DetectionLogStatusCode.PENDING.dbCode());
        ReflectionTestUtils.setField(s1, "id", 2);
        ReflectionTestUtils.setField(s2, "id", 1);
        given(detectionLogStatusRepository.findByDetectionLogIdOrderByChangedAtDescIdDesc(LOG_ID))
                .willReturn(List.of(s1, s2));

        DetectionLogResponseDto.StatusHistory result =
                detectionLogService.statusHistory(PROCTOR_ID, LOG_ID);

        assertThat(result.getStatusHistory()).hasSize(2);
        assertThat(result.getStatusHistory().get(0).getCode()).isEqualTo("DET_CFM");
        assertThat(result.getStatusHistory().get(1).getCode()).isEqualTo("DET_PND");
    }

    // ==================================================================== fixtures

    private static DetectionLogRequestDto.UpdateVerdict updateVerdictReq(boolean verdict) {
        DetectionLogRequestDto.UpdateVerdict r = new DetectionLogRequestDto.UpdateVerdict();
        ReflectionTestUtils.setField(r, "verdict", verdict);
        return r;
    }

    private static Exam examWithProctor(Integer proctorId) {
        Proctor proctor = Proctor.builder()
                .email("p@s.com").password("$2a$10$xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx")
                .name("감독").build();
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

    private static Examinee examineeWithProctor(Integer proctorId) {
        Exam exam = examWithProctor(proctorId);
        Examinee examinee = Examinee.builder()
                .exam(exam).name("홍").email("h@s.com").pinCode("111111").build();
        ReflectionTestUtils.setField(examinee, "id", EXAMINEE_ID);
        return examinee;
    }

    private static DetectionLog detectionLogWithProctor(Integer proctorId, String vlmScenario) {
        Examinee examinee = examineeWithProctor(proctorId);
        DetectionLog log = DetectionLog.builder()
                .examinee(examinee)
                .detectedAt(LocalDateTime.of(2026, 4, 20, 10, 15, 0))
                .detectionType(DetectionType.SUSPICIOUS)
                .vlmResult("응시자가 스마트폰을 조작하고 있습니다.")
                .vlmScenario(vlmScenario)
                .confidence(new BigDecimal("0.9345"))
                .imageUrl(IMAGE_KEY)
                .rawInference(null)
                .build();
        ReflectionTestUtils.setField(log, "id", LOG_ID);
        return log;
    }
}
