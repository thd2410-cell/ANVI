package com.ssafy.anvi.web.domain.examinee.type;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 응시자 도메인 상태 코드. code_detail 테이블의 (group_id='TKR') 활성 코드와 1:1 대응.
 *
 * 사용 규약:
 *   - dbCode() — DB(`examinee_status.code`) 와 주고받는 식별자. 영구 저장 값.
 *   - responseValue() — 프론트 응답에 노출되는 의미 라벨 ("REGISTERED" 등).
 *   - tryFromDbCode(String) — DB→enum 변환 (Optional). 모든 read 경로에서 사용.
 *   - canTransitionTo(ExamineeStatusCode) — FSM 가드 (App Server 가 사용 예정, Web 미사용).
 *
 * fromDbCode(...) 는 의도적으로 만들지 않는다 — Web Server 는 응시자 상태 변경 엔드포인트가 없어
 * "외부 입력 → enum" 매핑이 필요 없고, 알 수 없는 DB 코드는 호출부에서 raw 문자열로 노출 + log.warn 으로 처리한다.
 */
public enum ExamineeStatusCode {
    REGISTERED ("TKR_REG", "REGISTERED"),
    CONNECTED  ("TKR_CON", "CONNECTED"),
    COMPLETED  ("TKR_CMP", "COMPLETED"),
    ABSENT     ("TKR_ABS", "ABSENT");

    private final String dbCode;
    private final String responseValue;

    ExamineeStatusCode(String dbCode, String responseValue) {
        this.dbCode = dbCode;
        this.responseValue = responseValue;
    }

    public String dbCode() {
        return dbCode;
    }

    public String responseValue() {
        return responseValue;
    }

    private static final Map<String, ExamineeStatusCode> BY_DB_CODE =
            Stream.of(values()).collect(Collectors.toUnmodifiableMap(c -> c.dbCode, c -> c));

    /**
     * FSM (database_schema.md §6.2):
     *   REGISTERED → CONNECTED, ABSENT
     *   CONNECTED  → COMPLETED, ABSENT
     *   COMPLETED  → (terminal)
     *   ABSENT     → (terminal)
     *
     * Web Server 는 등록 시 REGISTERED INSERT 만 수행. CONNECTED/COMPLETED 전이는 App Server
     */
    private static final Map<ExamineeStatusCode, Set<ExamineeStatusCode>> TRANSITIONS = Map.of(
            REGISTERED, EnumSet.of(CONNECTED, ABSENT),
            CONNECTED,  EnumSet.of(COMPLETED, ABSENT),
            COMPLETED,  EnumSet.noneOf(ExamineeStatusCode.class),
            ABSENT,     EnumSet.noneOf(ExamineeStatusCode.class)
    );

    /**
     * 현재 상태에서 target 상태로 전이 가능한지 검증.
     */
    public boolean canTransitionTo(ExamineeStatusCode target) {
        return TRANSITIONS.get(this).contains(target);
    }

    /**
     * DB code → enum (Optional). 알 수 없는 코드면 empty 반환 — 호출부가 raw 문자열 노출 + log.warn 으로 처리.
     */
    public static Optional<ExamineeStatusCode> tryFromDbCode(String code) {
        return Optional.ofNullable(BY_DB_CODE.get(code));
    }
}
