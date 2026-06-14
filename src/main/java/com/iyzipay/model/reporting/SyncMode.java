package com.iyzipay.model.reporting;

public enum SyncMode {

    CLASSIC_PAGING("CLASSIC_PAGING"),
    CURSOR_PAGING("CURSOR_PAGING"),
    INCREMENTAL_SNAPSHOT("INCREMENTAL_SNAPSHOT");

    private final String value;

    SyncMode(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static SyncMode fromValue(String value) {
        if (value == null) {
            return CLASSIC_PAGING;
        }
        for (SyncMode mode : SyncMode.values()) {
            if (mode.value.equalsIgnoreCase(value)) {
                return mode;
            }
        }
        return CLASSIC_PAGING;
    }
}
