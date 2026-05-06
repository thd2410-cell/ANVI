package com.ssafy.anvi.web.domain.device.type;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 응시자 기기 상태 코드. code_detail 테이블의 (group_id='DEV') 활성 코드와 1:1 대응.
 *
 * 사용 규약:
 * - dbCode() — DB(examinee_device_status.code, CHAR(7)) 와 주고받는 식별자
 * - responseValue() — 프론트 응답에 노출되는 의미 라벨
 * - tryFromDbCode(String) — DB→enum (Optional). CHAR(7) 패딩 trim 내부 처리
 *
 * fromDbCode(...) 는 만들지 않는다 — Web Server 는 device 상태 변경 endpoint 가 없어
 * "외부 입력 → enum" 매핑이 필요 없음. 알 수 없는 DB 코드는 호출부에서 raw 문자열로 노출 + log.warn.
 */
@Getter
@RequiredArgsConstructor
public enum DeviceStatusCode {
    CONNECTED   ("DEV_CON", "CONNECTED"),
    DISCONNECTED("DEV_DIS", "DISCONNECTED"),
    COMPLETED   ("DEV_CMP", "COMPLETED");

    private final String dbCode;
    private final String responseValue;

    private static final Map<String, DeviceStatusCode> BY_DB_CODE =
            Stream.of(values()).collect(Collectors.toUnmodifiableMap(c -> c.dbCode, c -> c));

    /**
     * DB code → enum (Optional).
     * - CHAR(7) 컬럼에서 읽힌 값이 trailing space 패딩을 가질 수 있어 trim 후 매칭
     * - null/blank 입력 → empty
     * - 알 수 없는 코드 → empty (호출자가 raw 값 노출 + log.warn)
     */
    public static Optional<DeviceStatusCode> tryFromDbCode(String code) {
        if (code == null) return Optional.empty();
        String trimmed = code.trim();
        if (trimmed.isEmpty()) return Optional.empty();
        return Optional.ofNullable(BY_DB_CODE.get(trimmed));
    }
}
