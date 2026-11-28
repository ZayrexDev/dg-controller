package xyz.zcraft.dg.controller.data;

import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum OperationType {
    PING,
    REQUEST_DEVICES,
    SET_INTENSITY,
    ADD_INTENSITY,
    REDUCE_STRENGTH,
    RESET_INTENSITY,
    SET_TEMP_INTENSITY,
    SEND_PULSE,
    CLEAR_PULSE,
    CLEAR_OPERATE;

    @JsonValue
    public String wireName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
