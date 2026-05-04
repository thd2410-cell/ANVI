package com.ssafy.anvi.web.domain.detection.type;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 감지 로그 리뷰 상태 코드. code_detail 의 (group_id='DET') 활성 코드와 1:1 대응.
 *
 * 사용 규약 (ExamineeStatusCode 패턴 동일):
 *   - dbCode() — DB(`detection_log_status.code`) 와 주고받는 식별자. 영구 저장 값.
 *   - responseValue() — 프론트 응답에 노출되는 의미 라벨 ("PENDING" 등). 단, 본 도메인의 5.5 응답은 raw 노출이 표준.
 *   - tryFromDbCode(String) — DB→enum 변환 (Optional). 알 수 없는 코드는 호출부가 raw 문자열로 노출 + log.warn.
 *   - canTransitionTo(DetectionLogStatusCode) — FSM 가드. 정정 허용 정책 (CONFIRMED ↔ FALSE_POSITIVE).
 *
 * fromDbCode(...) 는 의도적으로 만들지 않는다 — Web Server 는 외부 입력 → enum 매핑이 필요한 endpoint 가 없다.
 */
public enum DetectionLogStatusCode {
    PENDING        ("DET_PND", "PENDING"),
    CONFIRMED      ("DET_CFM", "CONFIRMED"),
    FALSE_POSITIVE ("DET_FPS", "FALSE_POSITIVE");

    private final String dbCode;
    private final String responseValue;

    DetectionLogStatusCode(String dbCode, String responseValue) {
        this.dbCode = dbCode;
        this.responseValue = responseValue;
    }

    public String dbCode() {
        return dbCode;
    }

    public String responseValue() {
        return responseValue;
    }

    private static final Map<String, DetectionLogStatusCode> BY_DB_CODE =
            Stream.of(values()).collect(Collectors.toUnmodifiableMap(c -> c.dbCode, c -> c));

    /**
     * FSM — 정정 허용 정책으로 종단 상태 간 전환도 허용.
     *   PENDING        → CONFIRMED, FALSE_POSITIVE   (1차 판정)
     *   CONFIRMED      → FALSE_POSITIVE              (감독관 정정)
     *   FALSE_POSITIVE → CONFIRMED                   (감독관 정정)
     *
     * 동일 코드로의 self-transition 은 service 단에서 no-op 처리 (이력 INSERT 안 함).
     */
    private static final Map<DetectionLogStatusCode, Set<DetectionLogStatusCode>> TRANSITIONS = Map.of(
            PENDING,        EnumSet.of(CONFIRMED, FALSE_POSITIVE),
            CONFIRMED,      EnumSet.of(FALSE_POSITIVE),
            FALSE_POSITIVE, EnumSet.of(CONFIRMED)
    );

    /**
     * 현재 상태에서 target 상태로 전이 가능한지 검증.
     */
    public boolean canTransitionTo(DetectionLogStatusCode target) {
        return TRANSITIONS.get(this).contains(target);
    }

    /**
     * DB code → enum (Optional). 알 수 없는 코드면 empty 반환.
     */
    public static Optional<DetectionLogStatusCode> tryFromDbCode(String code) {
        return Optional.ofNullable(BY_DB_CODE.get(code));
    }
}
