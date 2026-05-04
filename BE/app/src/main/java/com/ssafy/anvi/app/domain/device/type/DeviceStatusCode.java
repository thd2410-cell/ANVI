package com.ssafy.anvi.app.domain.device.type;

import com.ssafy.anvi.app.global.exception.BusinessException;
import com.ssafy.anvi.app.global.exception.ErrorCode;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public enum DeviceStatusCode {
    CONNECTED    ("DEV_CON", "CONNECTED"),
    PAUSED       ("DEV_PAU", "PAUSED"),
    DISCONNECTED ("DEV_DIS", "DISCONNECTED"),
    COMPLETED    ("DEV_CMP", "COMPLETED");

    private final String dbCode;
    private final String responseValue;

    DeviceStatusCode(String dbCode, String responseValue) {
        this.dbCode = dbCode;
        this.responseValue = responseValue;
    }

    public String dbCode()        { return dbCode; }
    public String responseValue() { return responseValue; }

    private static final Map<String, DeviceStatusCode> BY_DB_CODE =
            Stream.of(values()).collect(Collectors.toUnmodifiableMap(c -> c.dbCode, c -> c));

    private static final Map<DeviceStatusCode, EnumSet<DeviceStatusCode>> TRANSITIONS = Map.of(
            CONNECTED,    EnumSet.of(PAUSED, DISCONNECTED, COMPLETED),
            PAUSED,       EnumSet.of(CONNECTED, DISCONNECTED, COMPLETED),
            DISCONNECTED, EnumSet.of(CONNECTED),
            COMPLETED,    EnumSet.noneOf(DeviceStatusCode.class)
    );

    public boolean canTransitionTo(DeviceStatusCode target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public static DeviceStatusCode fromDbCode(String code) {
        DeviceStatusCode v = BY_DB_CODE.get(code);
        if (v == null) throw new BusinessException(ErrorCode.DEVICE_INVALID_STATUS_CODE);
        return v;
    }

    public static Optional<DeviceStatusCode> tryFromDbCode(String code) {
        return Optional.ofNullable(BY_DB_CODE.get(code));
    }
}
