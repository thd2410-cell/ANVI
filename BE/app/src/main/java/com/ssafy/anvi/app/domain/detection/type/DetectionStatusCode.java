package com.ssafy.anvi.app.domain.detection.type;

import com.ssafy.anvi.app.global.exception.BusinessException;
import com.ssafy.anvi.app.global.exception.ErrorCode;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public enum DetectionStatusCode {
    PENDING   ("DET_PND", "판단 대기"),
    CONFIRMED ("DET_CNF", "부정행위 확정"),
    FALSE_POSITIVE  ("DET_FPS", "오탐 처리");

    private final String dbCode;
    private final String responseValue;

    DetectionStatusCode(String dbCode, String responseValue) {
        this.dbCode = dbCode;
        this.responseValue = responseValue;
    }

    public String dbCode()        { return dbCode; }
    public String responseValue() { return responseValue; }

    private static final Map<String, DetectionStatusCode> BY_DB_CODE =
            Stream.of(values()).collect(Collectors.toUnmodifiableMap(c -> c.dbCode, c -> c));

    private static final Map<DetectionStatusCode, Set<DetectionStatusCode>> TRANSITIONS = Map.of(
            PENDING,        EnumSet.of(CONFIRMED, FALSE_POSITIVE),
            CONFIRMED,      EnumSet.of(FALSE_POSITIVE),
            FALSE_POSITIVE, EnumSet.of(CONFIRMED)
    );

    public boolean canTransitionTo(DetectionStatusCode target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public static DetectionStatusCode fromDbCode(String code) {
        DetectionStatusCode v = BY_DB_CODE.get(code);
        if (v == null) throw new BusinessException(ErrorCode.DETECTION_INVALID_STATUS_CODE);
        return v;
    }

    public static Optional<DetectionStatusCode> tryFromDbCode(String code) {
        return Optional.ofNullable(BY_DB_CODE.get(code));
    }
}