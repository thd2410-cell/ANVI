package com.ssafy.anvi.web.domain.exam.type;

import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 시험 도메인 상태 코드. code_detail 테이블의 (group_id='EXM') 활성 코드와 1:1 대응.
 *
 * 사용 규약:
 *   - dbCode() — DB(`exam_status.code`) 와 주고받는 식별자. 영구 저장 값.
 *   - responseValue() — 프론트 응답에 노출되는 의미 라벨 ("SCHEDULED" 등).
 *   - fromDbCode(String) — DB→enum 변환. 매칭 실패 시 EXAM-004.
 *   - canTransitionTo(ExamStatusCode) — FSM 가드. SCHEDULED→IN_PROGRESS/CANCELLED, IN_PROGRESS→COMPLETED 만 허용.
 *
 * 한글 라벨(code_detail.value, 예: "시험 예정") 은 운영 변경 가능성이 있어 enum 에 두지 않는다.
 * 필요 시 별도 lookup repository 로 분리한다.
 */
public enum ExamStatusCode {
    SCHEDULED  ("EXM_SCH", "SCHEDULED"),
    IN_PROGRESS("EXM_PRG", "IN_PROGRESS"),
    COMPLETED  ("EXM_CMP", "COMPLETED"),
    CANCELLED  ("EXM_CAN", "CANCELLED");

    private final String dbCode;
    private final String responseValue;

    ExamStatusCode(String dbCode, String responseValue) {
        this.dbCode = dbCode;
        this.responseValue = responseValue;
    }

    public String dbCode() {
        return dbCode;
    }

    public String responseValue() {
        return responseValue;
    }

    private static final Map<String, ExamStatusCode> BY_DB_CODE =
            Stream.of(values()).collect(Collectors.toUnmodifiableMap(c -> c.dbCode, c -> c));

    private static final Map<ExamStatusCode, Set<ExamStatusCode>> TRANSITIONS = Map.of(
            SCHEDULED,   EnumSet.of(IN_PROGRESS, CANCELLED),
            IN_PROGRESS, EnumSet.of(COMPLETED),
            COMPLETED,   EnumSet.noneOf(ExamStatusCode.class),
            CANCELLED,   EnumSet.noneOf(ExamStatusCode.class)
    );

    /**
     * 현재 상태에서 target 상태로 전이 가능한지 검증.
     */
    public boolean canTransitionTo(ExamStatusCode target) {
        return TRANSITIONS.get(this).contains(target);
    }

    /**
     * DB code -> enum. 매칭 실패 시 ErrorCode#EXAM_INVALID_STATUS_CODE 로 throw.
     */
    public static ExamStatusCode fromDbCode(String code) {
        ExamStatusCode v = BY_DB_CODE.get(code);
        if (v == null) {
            throw new BusinessException(ErrorCode.EXAM_INVALID_STATUS_CODE);
        }
        return v;
    }

    /**
     * 알 수 없는 코드를 default 로 처리하고 싶을 때 사용. (예: 이력 없는 시험을 SCHEDULED 로 간주)
     */
    public static Optional<ExamStatusCode> tryFromDbCode(String code) {
        return Optional.ofNullable(BY_DB_CODE.get(code));
    }
}
