package com.zaeemrashid.order_service.constants;

public final class CassandraConstants {

    private CassandraConstants() {
    }

    public static final String CREATED = "CREATED";
    public static final String PROCESSING = "PROCESSING";

    public static final String RESERVED = "RESERVED";
    public static final String RELEASED = "RELEASED";

    public static final String CONFIRMED = "CONFIRMED";

    public static final String REJECTED_INVALID_PRODUCT = "REJECTED_INVALID_PRODUCT";
    public static final String REJECTED_INSUFFICIENT_INVENTORY = "REJECTED_INSUFFICIENT_INVENTORY";
    public static final String REJECTED_ATTEMPTS = "REJECTED_ATTEMPTS";
    public static final String REJECTED = "REJECTED";
}
