package com.ssafy.anvi.app.domain.exam.type;

import com.ssafy.anvi.app.global.exception.BusinessException;
import com.ssafy.anvi.app.global.exception.ErrorCode;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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

    public String dbCode()        { return dbCode; }
    public String responseValue() { return responseValue; }

    private static final Map<String, ExamineeStatusCode> BY_DB_CODE =
            Stream.of(values()).collect(Collectors.toUnmodifiableMap(c -> c.dbCode, c -> c));

    // App Server가 처리하는 전이만 정의 (TKR_REG/ABS는 Web Server 전용)
    private static final Map<ExamineeStatusCode, EnumSet<ExamineeStatusCode>> TRANSITIONS = Map.of(
            REGISTERED, EnumSet.of(CONNECTED),
            CONNECTED,  EnumSet.of(COMPLETED),
            COMPLETED,  EnumSet.noneOf(ExamineeStatusCode.class),
            ABSENT,     EnumSet.noneOf(ExamineeStatusCode.class)
    );

    public boolean canTransitionTo(ExamineeStatusCode target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public static ExamineeStatusCode fromDbCode(String code) {
        ExamineeStatusCode v = BY_DB_CODE.get(code);
        if (v == null) throw new BusinessException(ErrorCode.EXAMINEE_INVALID_STATUS_CODE);
        return v;
    }

    public static Optional<ExamineeStatusCode> tryFromDbCode(String code) {
        return Optional.ofNullable(BY_DB_CODE.get(code));
    }
}