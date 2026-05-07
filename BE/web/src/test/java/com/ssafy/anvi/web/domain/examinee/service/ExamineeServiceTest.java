package com.ssafy.anvi.web.domain.examinee.service;

import com.ssafy.anvi.web.domain.detection.repository.DetectionLogRepository;
import com.ssafy.anvi.web.domain.device.dto.DeviceResponseDto;
import com.ssafy.anvi.web.domain.device.service.DeviceService;
import com.ssafy.anvi.web.domain.device.type.AiDelegate;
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
import com.ssafy.anvi.web.domain.precheck.dto.PrecheckResponseDto;
import com.ssafy.anvi.web.domain.precheck.service.PrecheckService;
import com.ssafy.anvi.web.domain.proctor.entity.Proctor;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import com.ssafy.anvi.web.global.mail.ExamineePinMail;
import com.ssafy.anvi.web.global.mail.MailDispatcher;
import org.junit.jupiter.api.BeforeEach;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ExamineeServiceTest {

    @Mock private ExamineeRepository examineeRepository;
    @Mock private ExamineeStatusRepository examineeStatusRepository;
    @Mock private ExamRepository examRepository;
    @Mock private ExamStatusRepository examStatusRepository;
    @Mock private DetectionLogRepository detectionLogRepository;
    @Mock private DeviceService deviceService;
    @Mock private PrecheckService precheckService;
    @Mock private PinGenerator pinGenerator;
    @Mock private MailDispatcher mailDispatcher;

    @InjectMocks
    private ExamineeService examineeService;

    private static final Integer PROCTOR_ID = 1;
    private static final Integer OTHER_PROCTOR_ID = 99;
    private static final Integer EXAM_ID = 10;
    private static final Integer EXAMINEE_ID = 100;
    private static final String BASE_URL = "http://localhost:9090";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(examineeService, "baseUrl", BASE_URL);
        // self-proxy 주입 — bulkRegister 가 self.registerOneIsolated 를 호출함.
        // 단위 테스트에선 트랜잭션 propagation 자체가 검증 대상이 아니므로 자기 자신을 self 로 주입.
        ReflectionTestUtils.setField(examineeService, "self", examineeService);
    }

    // ============================================================ 4.1 등록

    @Test
    @DisplayName("정상 등록 시 응시자 + REGISTERED 상태이력 INSERT, 트랜잭션 비활성 fallback 으로 메일 즉시 발송된다. 이메일은 정규화되어 저장된다.")
    void register_Success() {
        // [Given]
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(examStatusRow(exam, ExamStatusCode.SCHEDULED.dbCode())));
        given(examineeRepository.countByExamIdAndDeletedFalse(EXAM_ID)).willReturn(0L);
        given(pinGenerator.generateUniqueWithinExam(EXAM_ID)).willReturn("123456");
        given(examineeRepository.save(any(Examinee.class)))
                .willAnswer(inv -> inv.getArgument(0, Examinee.class));

        // 입력은 의도적으로 mixed case + 공백 — 정규화되어 저장/메일 발송이 일어나야 함
        ExamineeRequestDto.Register req = registerReq("홍길동", "  HONG@ssafy.com ");

        // [When]
        ExamineeResponseDto.Created resp = examineeService.register(PROCTOR_ID, EXAM_ID, req);

        // [Then]
        assertThat(resp.getName()).isEqualTo("홍길동");
        assertThat(resp.getPinCode()).isEqualTo("123456");
        // 이메일 중복 검사가 정규화된 값으로 호출됐는지 검증
        verify(examineeRepository, times(1))
                .existsByExamIdAndEmailAndDeletedFalse(EXAM_ID, "hong@ssafy.com");
        // 저장되는 엔티티의 email 필드가 정규화된 값인지 캡처해서 단언
        org.mockito.ArgumentCaptor<Examinee> captor = org.mockito.ArgumentCaptor.forClass(Examinee.class);
        verify(examineeRepository, times(1)).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("hong@ssafy.com");
        verify(examineeStatusRepository, times(1)).save(any(ExamineeStatus.class));
        // sendPinAfterCommit 의 fallback (트랜잭션 비활성) → 즉시 발송, 메일 컨텍스트의 핵심 필드 검증
        ArgumentCaptor<ExamineePinMail> mailCaptor = ArgumentCaptor.forClass(ExamineePinMail.class);
        verify(mailDispatcher, times(1)).dispatchExamineePin(mailCaptor.capture());
        ExamineePinMail sent = mailCaptor.getValue();
        assertThat(sent.to()).isEqualTo("hong@ssafy.com");
        assertThat(sent.examineeName()).isEqualTo("홍길동");
        assertThat(sent.examTitle()).isEqualTo("중간고사");
        assertThat(sent.pinCode()).isEqualTo("123456");
        assertThat(sent.scheduledStart()).isEqualTo(java.time.LocalDateTime.of(2026, 5, 1, 9, 0));
    }

    @Test
    @DisplayName("시험이 존재하지 않으면 EXAM_NOT_FOUND.")
    void register_ExamNotFound() {
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> examineeService.register(PROCTOR_ID, EXAM_ID, registerReq("홍", "h@s.com")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_NOT_FOUND);
        verify(examineeRepository, never()).save(any());
    }

    @Test
    @DisplayName("타 감독관 시험이면 EXAM_NOT_FOUND (존재 여부 비공개 정책).")
    void register_OtherProctorExam_ReturnsExamNotFound() {
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID))
                .willReturn(Optional.of(examWithProctor(OTHER_PROCTOR_ID)));

        // resource ID enumeration 방지: ACCESS_DENIED 대신 NOT_FOUND 로 통일
        assertThatThrownBy(() -> examineeService.register(PROCTOR_ID, EXAM_ID, registerReq("홍", "h@s.com")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_NOT_FOUND);
    }

    @Test
    @DisplayName("시험이 COMPLETED/CANCELLED 면 EXAMINEE_EXAM_NOT_REGISTRABLE.")
    void register_ExamFinished_ReturnsNotRegistrable() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(examStatusRow(exam, ExamStatusCode.COMPLETED.dbCode())));

        assertThatThrownBy(() -> examineeService.register(PROCTOR_ID, EXAM_ID, registerReq("홍", "h@s.com")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAMINEE_EXAM_NOT_REGISTRABLE);
        verify(pinGenerator, never()).generateUniqueWithinExam(any());
    }

    @Test
    @DisplayName("같은 시험에 동일 이메일이 이미 있으면 EXAMINEE_DUPLICATE_EMAIL (대소문자/공백 정규화 후 비교).")
    void register_DuplicateEmail_ReturnsDuplicateEmail() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(examStatusRow(exam, ExamStatusCode.SCHEDULED.dbCode())));
        given(examineeRepository.countByExamIdAndDeletedFalse(EXAM_ID)).willReturn(0L);
        // 입력은 "  HONG@SSAFY.com " — 정규화 후 "hong@ssafy.com" 으로 중복 검사가 이뤄져야 함
        given(examineeRepository.existsByExamIdAndEmailAndDeletedFalse(EXAM_ID, "hong@ssafy.com"))
                .willReturn(true);

        ExamineeRequestDto.Register req = registerReq("홍", "  HONG@SSAFY.com ");

        assertThatThrownBy(() -> examineeService.register(PROCTOR_ID, EXAM_ID, req))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAMINEE_DUPLICATE_EMAIL);
        verify(pinGenerator, never()).generateUniqueWithinExam(any());
        verify(examineeRepository, never()).save(any(Examinee.class));
    }

    @Test
    @DisplayName("DB 에 알 수 없는 상태 코드가 들어 있으면 fail-close 로 등록 차단 (EXAM_INVALID_STATUS_CODE).")
    void register_UnknownExamStatusCode_FailClose() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(examStatusRow(exam, "EXM_???"))); // 알 수 없는 코드

        assertThatThrownBy(() -> examineeService.register(PROCTOR_ID, EXAM_ID, registerReq("홍", "h@s.com")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_INVALID_STATUS_CODE);
        verify(pinGenerator, never()).generateUniqueWithinExam(any());
        verify(examineeRepository, never()).save(any());
    }

    @Test
    @DisplayName("정원이 가득 찼으면 EXAMINEE_EXAM_FULL.")
    void register_Full_ReturnsExamFull() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(examStatusRow(exam, ExamStatusCode.SCHEDULED.dbCode())));
        given(examineeRepository.countByExamIdAndDeletedFalse(EXAM_ID)).willReturn(100L); // == maxExaminees

        assertThatThrownBy(() -> examineeService.register(PROCTOR_ID, EXAM_ID, registerReq("홍", "h@s.com")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAMINEE_EXAM_FULL);
    }

    // ============================================================ bulkRegister (composite)

    @Test
    @DisplayName("bulkRegister: null/빈 리스트면 즉시 ExamineeBulkResult.empty() 반환 (no-op).")
    void bulkRegister_NullOrEmpty_NoOp() {
        Exam exam = examWithProctor(PROCTOR_ID);

        ExamineeBulkResult r1 = examineeService.bulkRegister(exam, null);
        ExamineeBulkResult r2 = examineeService.bulkRegister(exam, List.of());

        assertThat(r1.successes()).isEmpty();
        assertThat(r1.failures()).isEmpty();
        assertThat(r2.successes()).isEmpty();
        assertThat(r2.failures()).isEmpty();
        verify(examineeRepository, never()).save(any(Examinee.class));
        verify(mailDispatcher, never()).dispatchExamineePin(any(ExamineePinMail.class));
    }

    @Test
    @DisplayName("bulkRegister: 정상 요청은 N명 모두 successes 에 누적 + N개 상태이력 + N개 메일 예약.")
    void bulkRegister_AllSuccess_AccumulatesInSuccesses() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examineeRepository.countByExamIdAndDeletedFalse(EXAM_ID)).willReturn(0L);
        given(pinGenerator.generateUniqueWithinExam(EXAM_ID))
                .willReturn("111111", "222222", "333333");
        given(examineeRepository.save(any(Examinee.class)))
                .willAnswer(inv -> inv.getArgument(0, Examinee.class));

        List<ExamineeRequestDto.Register> requests = List.of(
                registerReq("김", "kim@s.com"),
                registerReq("이", "lee@s.com"),
                registerReq("박", "park@s.com")
        );

        ExamineeBulkResult result = examineeService.bulkRegister(exam, requests);

        assertThat(result.successes()).hasSize(3);
        assertThat(result.failures()).isEmpty();
        verify(examineeRepository, times(3)).save(any(Examinee.class));
        verify(examineeStatusRepository, times(3)).save(any(ExamineeStatus.class));
        verify(mailDispatcher, times(3)).dispatchExamineePin(any(ExamineePinMail.class));
    }

    @Test
    @DisplayName("bulkRegister: 정원이 차오르면 그 시점부터 후속 응시자가 EXAMINEE_EXAM_FULL 로 failures 에 누적된다 (시험은 commit 유지).")
    void bulkRegister_CapacityFillsUp_RemainingFail() {
        Exam exam = examWithProctor(PROCTOR_ID);    // maxExaminees=100
        // 첫 호출은 99 → 1명 등록 OK (99+1=100), 두 번째 호출은 100 → 100+1>100 → EXAM_FULL
        given(examineeRepository.countByExamIdAndDeletedFalse(EXAM_ID))
                .willReturn(99L, 100L);
        given(pinGenerator.generateUniqueWithinExam(EXAM_ID)).willReturn("111111");
        given(examineeRepository.save(any(Examinee.class)))
                .willAnswer(inv -> inv.getArgument(0, Examinee.class));

        List<ExamineeRequestDto.Register> requests = List.of(
                registerReq("김", "kim@s.com"),
                registerReq("이", "lee@s.com")
        );

        ExamineeBulkResult result = examineeService.bulkRegister(exam, requests);

        assertThat(result.successes()).hasSize(1);
        assertThat(result.failures()).hasSize(1);
        assertThat(result.failures().get(0).index()).isEqualTo(1);
        assertThat(result.failures().get(0).errorCode()).isEqualTo("EXAMINEE-003");
    }

    @Test
    @DisplayName("bulkRegister: 배열 내 이메일 중복은 두 번째 응시자가 DB 차원 중복 검사로 실패 → failures 에 EXAMINEE-006.")
    void bulkRegister_IntraBatchDuplicate_SecondFailsWithDuplicate() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examineeRepository.countByExamIdAndDeletedFalse(EXAM_ID)).willReturn(0L);
        given(pinGenerator.generateUniqueWithinExam(EXAM_ID)).willReturn("111111");
        given(examineeRepository.save(any(Examinee.class)))
                .willAnswer(inv -> inv.getArgument(0, Examinee.class));
        // 첫 commit 후 두 번째 트랜잭션은 첫 commit 결과를 봄 → existsBy = true
        given(examineeRepository.existsByExamIdAndEmailAndDeletedFalse(EXAM_ID, "kim@s.com"))
                .willReturn(false, true);

        // 두 번째 항목이 첫 번째와 정규화 후 동일
        List<ExamineeRequestDto.Register> requests = List.of(
                registerReq("김", "kim@s.com"),
                registerReq("이", "  KIM@s.COM ")
        );

        ExamineeBulkResult result = examineeService.bulkRegister(exam, requests);

        assertThat(result.successes()).hasSize(1);
        assertThat(result.failures()).hasSize(1);
        assertThat(result.failures().get(0).index()).isEqualTo(1);
        assertThat(result.failures().get(0).errorCode()).isEqualTo("EXAMINEE-006");
        assertThat(result.failures().get(0).email()).isEqualTo("  KIM@s.COM ");
    }

    @Test
    @DisplayName("register 는 메일 발송을 MailDispatcher 에 위임한다 (직접 발송 X) — 실제 발송 책임/실패 swallow 는 dispatcher 가 가짐.")
    void register_DelegatesMailToDispatcher() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(examStatusRow(exam, ExamStatusCode.SCHEDULED.dbCode())));
        given(examineeRepository.countByExamIdAndDeletedFalse(EXAM_ID)).willReturn(0L);
        given(pinGenerator.generateUniqueWithinExam(EXAM_ID)).willReturn("999999");
        given(examineeRepository.save(any(Examinee.class)))
                .willAnswer(inv -> inv.getArgument(0, Examinee.class));

        ExamineeResponseDto.Created resp =
                examineeService.register(PROCTOR_ID, EXAM_ID, registerReq("홍", "h@s.com"));

        assertThat(resp).isNotNull();
        verify(examineeRepository, times(1)).save(any(Examinee.class));
        verify(examineeStatusRepository, times(1)).save(any(ExamineeStatus.class));
        verify(mailDispatcher, times(1)).dispatchExamineePin(any(ExamineePinMail.class));
    }

    // ============================================================ 4.2 수정

    @Test
    @DisplayName("name 만 변경 시 email 은 미변경 + 메일 발송 없음.")
    void update_NameOnly_KeepsEmail() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID, "홍길동", "hong@ssafy.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));

        ExamineeRequestDto.Update req = updateReq("이몽룡", null);
        examineeService.update(PROCTOR_ID, EXAMINEE_ID, req);

        assertThat(examinee.getName()).isEqualTo("이몽룡");
        assertThat(examinee.getEmail()).isEqualTo("hong@ssafy.com");
        verify(mailDispatcher, never()).dispatchExamineePin(any(ExamineePinMail.class));
    }

    @Test
    @DisplayName("이메일이 실제 변경되면 트랜잭션 비활성 fallback 으로 기존 PIN 이 새 이메일로 재발송된다 (PIN 재생성 X).")
    void update_EmailChanged_ResendsExistingPinToNewEmail() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID, "홍길동", "old@s.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));
        // exists 는 false (중복 없음) — Mockito 기본값으로도 동작하지만 의도 명시
        given(examineeRepository.existsByExamIdAndEmailAndDeletedFalse(EXAM_ID, "new@s.com"))
                .willReturn(false);

        // "  NEW@S.com " → 정규화 "new@s.com" 으로 entity/메일 양쪽 모두 적용
        ExamineeRequestDto.Update req = updateReq(null, "  NEW@S.com ");
        examineeService.update(PROCTOR_ID, EXAMINEE_ID, req);

        assertThat(examinee.getEmail()).isEqualTo("new@s.com");
        assertThat(examinee.getPinCode()).isEqualTo("111111");   // PIN 재생성 X
        verify(pinGenerator, never()).generateUniqueWithinExam(any());
        // 새 이메일 + 기존 PIN 으로 발송 검증
        ArgumentCaptor<ExamineePinMail> mailCaptor = ArgumentCaptor.forClass(ExamineePinMail.class);
        verify(mailDispatcher, times(1)).dispatchExamineePin(mailCaptor.capture());
        ExamineePinMail sent = mailCaptor.getValue();
        assertThat(sent.to()).isEqualTo("new@s.com");
        assertThat(sent.pinCode()).isEqualTo("111111");
        assertThat(sent.examTitle()).isEqualTo("중간고사");
    }

    @Test
    @DisplayName("update: 같은 시험 내 다른 응시자가 새 이메일을 이미 쓰고 있으면 EXAMINEE_DUPLICATE_EMAIL + 메일 미발송.")
    void update_NewEmailCollidesWithOther_ReturnsDuplicateEmail() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID, "홍길동", "old@s.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));
        // "  NEW@S.com " → 정규화 "new@s.com" 으로 중복 검사 호출되며 true 반환 (다른 응시자가 이미 사용)
        given(examineeRepository.existsByExamIdAndEmailAndDeletedFalse(EXAM_ID, "new@s.com"))
                .willReturn(true);

        ExamineeRequestDto.Update req = updateReq(null, "  NEW@S.com ");

        assertThatThrownBy(() -> examineeService.update(PROCTOR_ID, EXAMINEE_ID, req))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAMINEE_DUPLICATE_EMAIL);
        // 이메일 미변경 + 메일 발송 X
        assertThat(examinee.getEmail()).isEqualTo("old@s.com");
        verify(mailDispatcher, never()).dispatchExamineePin(any(ExamineePinMail.class));
    }

    @Test
    @DisplayName("update: 정규화 후 기존 값과 동일한 이메일이면 false-positive 방지를 위해 중복 검사/메일 발송 모두 건너뛴다.")
    void update_SameEmailAfterNormalize_SkipsDupCheck() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID, "홍길동", "hong@s.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));

        // 입력 "  HONG@S.com " → 정규화 "hong@s.com" == 기존 값 → 검사/발송 모두 skip
        ExamineeRequestDto.Update req = updateReq(null, "  HONG@S.com ");
        examineeService.update(PROCTOR_ID, EXAMINEE_ID, req);

        verify(examineeRepository, never())
                .existsByExamIdAndEmailAndDeletedFalse(any(), any());
        verify(mailDispatcher, never()).dispatchExamineePin(any(ExamineePinMail.class));
        assertThat(examinee.getEmail()).isEqualTo("hong@s.com"); // 동일 (변경 없음)
    }

    @Test
    @DisplayName("update: 이메일 필드가 null 이면 검사/메일 발송 모두 일어나지 않는다.")
    void update_EmailNull_SkipsDupCheck() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID, "홍길동", "hong@s.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));

        ExamineeRequestDto.Update req = updateReq("이몽룡", null);
        examineeService.update(PROCTOR_ID, EXAMINEE_ID, req);

        verify(examineeRepository, never())
                .existsByExamIdAndEmailAndDeletedFalse(any(), any());
        verify(mailDispatcher, never()).dispatchExamineePin(any(ExamineePinMail.class));
        assertThat(examinee.getName()).isEqualTo("이몽룡");
        assertThat(examinee.getEmail()).isEqualTo("hong@s.com");
    }

    @Test
    @DisplayName("Entity self-defending: Validation 우회로 빈 문자열/공백이 들어와도 기존 값을 유지한다.")
    void update_BlankFields_EntityIgnores() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID, "홍길동", "hong@ssafy.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));

        // Validation 을 우회한 가상 시나리오 — 빈 문자열, 공백만
        ExamineeRequestDto.Update req = updateReq("   ", "");
        examineeService.update(PROCTOR_ID, EXAMINEE_ID, req);

        // 어느 필드도 덮어써지지 않아야 함
        assertThat(examinee.getName()).isEqualTo("홍길동");
        assertThat(examinee.getEmail()).isEqualTo("hong@ssafy.com");
    }

    // ============================================================ 4.3 PIN 재발급

    @Test
    @DisplayName("PIN 재발급 시 새 PIN 으로 교체 + 메일 재발송.")
    void reissuePin_Success() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID, "홍", "h@s.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));
        given(pinGenerator.generateUniqueWithinExam(EXAM_ID)).willReturn("222222");

        ExamineeResponseDto.PinReissued resp = examineeService.reissuePin(PROCTOR_ID, EXAMINEE_ID);

        assertThat(resp.getPinCode()).isEqualTo("222222");
        assertThat(examinee.getPinCode()).isEqualTo("222222");
        ArgumentCaptor<ExamineePinMail> mailCaptor = ArgumentCaptor.forClass(ExamineePinMail.class);
        verify(mailDispatcher, times(1)).dispatchExamineePin(mailCaptor.capture());
        ExamineePinMail sent = mailCaptor.getValue();
        assertThat(sent.to()).isEqualTo("h@s.com");
        assertThat(sent.pinCode()).isEqualTo("222222");
        assertThat(sent.examTitle()).isEqualTo("중간고사");
    }

    // ============================================================ 4.4 목록

    @Test
    @DisplayName("목록 조회 시 권한 검증 후 currentStatus 매핑 + precheckDone batch 결과 + detectionStats batch 집계 (N+1 회피).")
    void list_Success() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));

        Examinee e1 = examineeRowOnly(101, exam);
        Examinee e2 = examineeRowOnly(102, exam);
        Page<Examinee> page = new PageImpl<>(List.of(e1, e2), Pageable.unpaged(), 2);
        given(examineeRepository.findByExamIdAndDeletedFalse(eq(EXAM_ID), any(Pageable.class))).willReturn(page);

        // findLatestByExamineeIds: 101 → TKR_CON, 102 → 없음 (이력 0건 → REGISTERED 디폴트)
        List<Object[]> latestRows = List.<Object[]>of(new Object[]{101, "TKR_CON", null});
        given(examineeStatusRepository.findLatestByExamineeIds(anyList())).willReturn(latestRows);

        // detection batch: 101 → CHEATING=2, SUSPICIOUS=3 / 102 → 통계 없음
        List<Object[]> detRows = List.<Object[]>of(
                new Object[]{101, "CHEATING", 2L},
                new Object[]{101, "SUSPICIOUS", 3L}
        );
        given(detectionLogRepository.countByExamineeIdsGroupByType(anyList())).willReturn(detRows);

        // precheck batch: 101 → 모두 통과(true), 102 → 누락 (Map 미포함 → getOrDefault(false))
        given(precheckService.resolvePrecheckDoneByExamineeIds(anyList()))
                .willReturn(Map.of(101, true));

        ExamineeResponseDto.ExamineeList resp = examineeService.list(PROCTOR_ID, EXAM_ID, 0, 20);

        assertThat(resp.getTotalElements()).isEqualTo(2);
        assertThat(resp.getExaminees()).hasSize(2);
        assertThat(resp.getExaminees().get(0).getCurrentStatus()).isEqualTo("CONNECTED");
        assertThat(resp.getExaminees().get(0).getPrecheckDone()).isTrue();
        assertThat(resp.getExaminees().get(0).getDetectionStats().getCheating()).isEqualTo(2L);
        assertThat(resp.getExaminees().get(0).getDetectionStats().getSuspicious()).isEqualTo(3L);
        assertThat(resp.getExaminees().get(1).getCurrentStatus()).isEqualTo("REGISTERED");
        assertThat(resp.getExaminees().get(1).getPrecheckDone()).isFalse();
        // 102 — 통계 없음 → zero()
        assertThat(resp.getExaminees().get(1).getDetectionStats().getCheating()).isEqualTo(0L);
        assertThat(resp.getExaminees().get(1).getDetectionStats().getSuspicious()).isEqualTo(0L);
    }

    // ============================================================ 4.5 상세

    @Test
    @DisplayName("상세 조회 시 device 가 없으면 device/precheck 모두 null.")
    void detail_NoDevice_DeviceAndPrecheckNull() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID, "홍", "h@s.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));
        given(examineeStatusRepository.findTopByExamineeIdOrderByChangedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.empty()); // 이력 없음 → REGISTERED 디폴트
        given(deviceService.resolveDeviceInfoOrNull(EXAMINEE_ID)).willReturn(null);
        given(precheckService.resolvePrecheckOrNull(EXAMINEE_ID)).willReturn(null);

        ExamineeResponseDto.Detail resp = examineeService.detail(PROCTOR_ID, EXAMINEE_ID);

        assertThat(resp.getCurrentStatus()).isEqualTo("REGISTERED");
        assertThat(resp.getDevice()).isNull();
        assertThat(resp.getPrecheck()).isNull();
    }

    @Test
    @DisplayName("상세 조회 시 device 는 있는데 precheck 는 없으면 device 만 매핑되고 precheck 는 null.")
    void detail_WithDevice_NoPrecheck_PrecheckNull() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID, "홍", "h@s.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));
        given(examineeStatusRepository.findTopByExamineeIdOrderByChangedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.empty());
        DeviceResponseDto.Info src = DeviceResponseDto.Info.builder()
                .deviceId(500)
                .deviceModel("Galaxy S24")
                .osVersion("Android 14")
                .appVersion("1.2.3")
                .aiDelegate(AiDelegate.NPU)
                .deviceInfo("{\"battery\":85}")
                .currentStatus("CONNECTED")
                .lastHeartbeat(LocalDateTime.of(2026, 5, 1, 10, 0))
                .createdAt(LocalDateTime.of(2026, 5, 1, 9, 0))
                .build();
        given(deviceService.resolveDeviceInfoOrNull(EXAMINEE_ID)).willReturn(src);
        given(precheckService.resolvePrecheckOrNull(EXAMINEE_ID)).willReturn(null);

        ExamineeResponseDto.Detail resp = examineeService.detail(PROCTOR_ID, EXAMINEE_ID);

        assertThat(resp.getDevice()).isNotNull();
        assertThat(resp.getDevice().getDeviceModel()).isEqualTo("Galaxy S24");
        assertThat(resp.getDevice().getAiDelegate()).isEqualTo("NPU");        // enum.name() 매핑
        assertThat(resp.getDevice().getDeviceInfo()).isEqualTo("{\"battery\":85}");
        assertThat(resp.getPrecheck()).isNull();
    }

    @Test
    @DisplayName("상세 조회 시 device 와 precheck 가 모두 있으면 PrecheckInfo 로 매핑된다 (allPassed 포함).")
    void detail_WithDeviceAndPrecheck_MapsToExamineePrecheckInfo() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID, "홍", "h@s.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));
        given(examineeStatusRepository.findTopByExamineeIdOrderByChangedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.empty());
        DeviceResponseDto.Info deviceSrc = DeviceResponseDto.Info.builder()
                .deviceId(500).deviceModel("Galaxy S24").osVersion("Android 14")
                .appVersion("1.2.3").aiDelegate(AiDelegate.NPU)
                .deviceInfo("{\"battery\":85}").currentStatus("CONNECTED")
                .lastHeartbeat(LocalDateTime.of(2026, 5, 1, 10, 0))
                .createdAt(LocalDateTime.of(2026, 5, 1, 9, 0))
                .build();
        given(deviceService.resolveDeviceInfoOrNull(EXAMINEE_ID)).willReturn(deviceSrc);

        PrecheckResponseDto.Result precheckSrc = PrecheckResponseDto.Result.builder()
                .deviceId(500)
                .identityVerified(true)
                .environmentVerified(true)
                .cameraPositionVerified(true)
                .batteryOptimizationOff(true)
                .allPassed(true)
                .deviceStatus("{\"battery\":85}")
                .build();
        given(precheckService.resolvePrecheckOrNull(EXAMINEE_ID)).willReturn(precheckSrc);

        ExamineeResponseDto.Detail resp = examineeService.detail(PROCTOR_ID, EXAMINEE_ID);

        assertThat(resp.getDevice()).isNotNull();
        assertThat(resp.getPrecheck()).isNotNull();
        assertThat(resp.getPrecheck().getIdentityVerified()).isTrue();
        assertThat(resp.getPrecheck().getEnvironmentVerified()).isTrue();
        assertThat(resp.getPrecheck().getCameraPositionVerified()).isTrue();
        assertThat(resp.getPrecheck().getBatteryOptimizationOff()).isTrue();
        assertThat(resp.getPrecheck().getAllPassed()).isTrue();
    }

    @Test
    @DisplayName("상세 조회 시 알 수 없는 코드는 raw 문자열 그대로 응답 (REGISTERED 로 위장 X).")
    void detail_UnknownCode_ReturnsRaw() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID, "홍", "h@s.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));

        ExamineeStatus row = examineeStatusRow(examinee, "TKR_???");
        given(examineeStatusRepository.findTopByExamineeIdOrderByChangedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.of(row));

        ExamineeResponseDto.Detail resp = examineeService.detail(PROCTOR_ID, EXAMINEE_ID);

        assertThat(resp.getCurrentStatus()).isEqualTo("TKR_???"); // raw 그대로
    }

    // ============================================================ 4.6 삭제

    @Test
    @DisplayName("삭제 시 examinee.delete() 호출 (soft delete).")
    void delete_SoftDeletes() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID, "홍", "h@s.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));

        examineeService.delete(PROCTOR_ID, EXAMINEE_ID);

        assertThat(examinee.getDeleted()).isTrue();
        assertThat(examinee.getDeletedAt()).isNotNull();
    }

    // ============================================================ 4.7 상태 이력

    @Test
    @DisplayName("상태 이력은 raw code 를 그대로 노출 (위장하지 않음).")
    void statusHistory_RawCodes() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID, "홍", "h@s.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));

        ExamineeStatus s1 = examineeStatusRow(examinee, ExamineeStatusCode.CONNECTED.dbCode());
        ExamineeStatus s2 = examineeStatusRow(examinee, ExamineeStatusCode.REGISTERED.dbCode());
        ReflectionTestUtils.setField(s1, "id", 2);
        ReflectionTestUtils.setField(s2, "id", 1);
        given(examineeStatusRepository.findByExamineeIdOrderByChangedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(List.of(s1, s2));

        ExamineeResponseDto.StatusHistory resp = examineeService.statusHistory(PROCTOR_ID, EXAMINEE_ID);

        assertThat(resp.getStatusHistory()).hasSize(2);
        assertThat(resp.getStatusHistory().get(0).getCode()).isEqualTo("TKR_CON");
        assertThat(resp.getStatusHistory().get(1).getCode()).isEqualTo("TKR_REG");
    }

    // ============================================================ 4.8 응시자 상세 dashboard

    @Test
    @DisplayName("dashboard: 정상 — examinee/exam/통계 3종 모두 채워진 응답.")
    void dashboard_Success() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID, "이OO", "lee@s.com", "111111");
        Exam exam = examinee.getExam();
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));

        // 첫 CONNECTED 이력
        ExamineeStatus connected = examineeStatusRow(examinee, ExamineeStatusCode.CONNECTED.dbCode());
        ReflectionTestUtils.setField(connected, "changedAt", LocalDateTime.of(2026, 4, 10, 13, 52));
        given(examineeStatusRepository.findFirstByExamineeIdAndCodeOrderByChangedAtAsc(
                EXAMINEE_ID, ExamineeStatusCode.CONNECTED.dbCode()))
                .willReturn(Optional.of(connected));

        // 응시자 현재 상태 — CONNECTED
        given(examineeStatusRepository.findTopByExamineeIdOrderByChangedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.of(connected));

        // 시험 현재 상태 — IN_PROGRESS
        ExamStatus examStatus = ExamStatus.of(exam, ExamStatusCode.IN_PROGRESS.dbCode());
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(exam.getId()))
                .willReturn(Optional.of(examStatus));

        // detection_type — CHEATING=2, SUSPICIOUS=3
        given(detectionLogRepository.countByDetectionTypeForExaminee(EXAMINEE_ID))
                .willReturn(List.<Object[]>of(
                        new Object[]{"CHEATING", 2L},
                        new Object[]{"SUSPICIOUS", 3L}));

        // verdict — pending=4, confirmed=1, falsePositive=0
        given(detectionLogRepository.countByVerdictForExaminee(EXAMINEE_ID))
                .willReturn(new Object[]{4L, 1L, 0L});

        // vlmScenario — PHN_001=1, GAZ_001=2
        given(detectionLogRepository.countByVlmScenarioForExaminee(EXAMINEE_ID))
                .willReturn(List.<Object[]>of(
                        new Object[]{"GAZ_001", 2L},
                        new Object[]{"PHN_001", 1L}));

        // device 연결 상태 — CONNECTED
        given(deviceService.resolveDeviceConnectionStatus(EXAMINEE_ID)).willReturn("CONNECTED");

        ExamineeResponseDto.Dashboard resp = examineeService.dashboard(PROCTOR_ID, EXAMINEE_ID);

        assertThat(resp.getExaminee().getName()).isEqualTo("이OO");
        assertThat(resp.getExaminee().getCurrentStatus()).isEqualTo("CONNECTED");
        assertThat(resp.getExaminee().getConnectedAt()).isEqualTo(LocalDateTime.of(2026, 4, 10, 13, 52));
        assertThat(resp.getExaminee().getDeviceConnectionStatus()).isEqualTo("CONNECTED");
        assertThat(resp.getExam().getCurrentStatus()).isEqualTo("IN_PROGRESS");
        assertThat(resp.getDetectionStats().getTotal()).isEqualTo(5L);
        assertThat(resp.getDetectionStats().getByType().getCheating()).isEqualTo(2L);
        assertThat(resp.getDetectionStats().getByType().getSuspicious()).isEqualTo(3L);
        assertThat(resp.getDetectionStats().getByVerdict().getPending()).isEqualTo(4L);
        assertThat(resp.getDetectionStats().getByVerdict().getConfirmed()).isEqualTo(1L);
        assertThat(resp.getDetectionStats().getByVerdict().getFalsePositive()).isEqualTo(0L);
        assertThat(resp.getDetectionStats().getByVlmScenario()).hasSize(2);
        assertThat(resp.getDetectionStats().getByVlmScenario().get(0).getCode()).isEqualTo("GAZ_001");
    }

    @Test
    @DisplayName("dashboard: 첫 CONNECTED 이력 없음 → connectedAt = null, deviceConnectionStatus 도 null.")
    void dashboard_NoConnectedHistory_NullConnectedAt() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID, "이OO", "lee@s.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));
        given(examineeStatusRepository.findFirstByExamineeIdAndCodeOrderByChangedAtAsc(
                EXAMINEE_ID, ExamineeStatusCode.CONNECTED.dbCode()))
                .willReturn(Optional.empty());
        given(examineeStatusRepository.findTopByExamineeIdOrderByChangedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.empty());
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.empty());
        given(detectionLogRepository.countByDetectionTypeForExaminee(EXAMINEE_ID)).willReturn(List.of());
        given(detectionLogRepository.countByVerdictForExaminee(EXAMINEE_ID))
                .willReturn(new Object[]{0L, 0L, 0L});
        given(detectionLogRepository.countByVlmScenarioForExaminee(EXAMINEE_ID)).willReturn(List.of());
        given(deviceService.resolveDeviceConnectionStatus(EXAMINEE_ID)).willReturn(null);

        ExamineeResponseDto.Dashboard resp = examineeService.dashboard(PROCTOR_ID, EXAMINEE_ID);

        assertThat(resp.getExaminee().getConnectedAt()).isNull();
        assertThat(resp.getExaminee().getCurrentStatus()).isEqualTo("REGISTERED");
        assertThat(resp.getExaminee().getDeviceConnectionStatus()).isNull();
        // exam 이력 0건 → SCHEDULED 디폴트
        assertThat(resp.getExam().getCurrentStatus()).isEqualTo("SCHEDULED");
    }

    @Test
    @DisplayName("dashboard: 감지 로그 0건 → total=0, byType/byVerdict 모두 0, byVlmScenario 빈 리스트.")
    void dashboard_NoDetections_AllZeros() {
        Examinee examinee = examineeWithProctor(PROCTOR_ID, "이OO", "lee@s.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));
        given(examineeStatusRepository.findFirstByExamineeIdAndCodeOrderByChangedAtAsc(
                EXAMINEE_ID, ExamineeStatusCode.CONNECTED.dbCode()))
                .willReturn(Optional.empty());
        given(examineeStatusRepository.findTopByExamineeIdOrderByChangedAtDescIdDesc(EXAMINEE_ID))
                .willReturn(Optional.empty());
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.empty());
        given(detectionLogRepository.countByDetectionTypeForExaminee(EXAMINEE_ID)).willReturn(List.of());
        given(detectionLogRepository.countByVerdictForExaminee(EXAMINEE_ID))
                .willReturn(new Object[]{0L, 0L, 0L});
        given(detectionLogRepository.countByVlmScenarioForExaminee(EXAMINEE_ID)).willReturn(List.of());
        given(deviceService.resolveDeviceConnectionStatus(EXAMINEE_ID)).willReturn(null);

        ExamineeResponseDto.Dashboard resp = examineeService.dashboard(PROCTOR_ID, EXAMINEE_ID);

        assertThat(resp.getDetectionStats().getTotal()).isEqualTo(0L);
        assertThat(resp.getDetectionStats().getByType().getCheating()).isEqualTo(0L);
        assertThat(resp.getDetectionStats().getByType().getSuspicious()).isEqualTo(0L);
        assertThat(resp.getDetectionStats().getByVerdict().getPending()).isEqualTo(0L);
        assertThat(resp.getDetectionStats().getByVlmScenario()).isEmpty();
    }

    @Test
    @DisplayName("dashboard: 타 감독관 응시자 → EXAMINEE_NOT_FOUND.")
    void dashboard_OtherProctor_ReturnsExamineeNotFound() {
        Examinee examinee = examineeWithProctor(OTHER_PROCTOR_ID, "이OO", "lee@s.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));

        assertThatThrownBy(() -> examineeService.dashboard(PROCTOR_ID, EXAMINEE_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAMINEE_NOT_FOUND);
    }

    // ============================================================ 권한 — 응시자 스코프

    @Test
    @DisplayName("응시자 스코프 메서드는 타 감독관이 호출 시 EXAMINEE_NOT_FOUND (존재 여부 비공개 정책).")
    void examineeScope_OtherProctor_ReturnsExamineeNotFound() {
        Examinee examinee = examineeWithProctor(OTHER_PROCTOR_ID, "홍", "h@s.com", "111111");
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(examinee));

        // resource ID enumeration 방지: ACCESS_DENIED 대신 NOT_FOUND 로 통일
        assertThatThrownBy(() -> examineeService.detail(PROCTOR_ID, EXAMINEE_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAMINEE_NOT_FOUND);
    }

    // ==================================================================== fixtures

    private static ExamineeRequestDto.Register registerReq(String name, String email) {
        ExamineeRequestDto.Register r = new ExamineeRequestDto.Register();
        ReflectionTestUtils.setField(r, "name", name);
        ReflectionTestUtils.setField(r, "email", email);
        return r;
    }

    private static ExamineeRequestDto.Update updateReq(String name, String email) {
        ExamineeRequestDto.Update r = new ExamineeRequestDto.Update();
        if (name != null) ReflectionTestUtils.setField(r, "name", name);
        if (email != null) ReflectionTestUtils.setField(r, "email", email);
        return r;
    }

    /**
     * exam(maxExaminees=100) + proctor(id=proctorId) 셋업. title="중간고사".
     */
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

    private static Examinee examineeWithProctor(Integer proctorId, String name, String email, String pin) {
        Exam exam = examWithProctor(proctorId);
        Examinee e = Examinee.builder().exam(exam).name(name).email(email).pinCode(pin).build();
        ReflectionTestUtils.setField(e, "id", EXAMINEE_ID);
        return e;
    }

    private static Examinee examineeRowOnly(Integer id, Exam exam) {
        Examinee e = Examinee.builder().exam(exam).name("응시자" + id).email(id + "@s.com").pinCode("000000").build();
        ReflectionTestUtils.setField(e, "id", id);
        return e;
    }

    private static ExamStatus examStatusRow(Exam exam, String code) {
        return ExamStatus.of(exam, code);
    }

    private static ExamineeStatus examineeStatusRow(Examinee examinee, String code) {
        return ExamineeStatus.of(examinee, code);
    }
}
