package com.zaeemrashid.order_service.dto;

public enum ReservationOutcome {
    RESERVED,
    REJECTED_INSUFFICIENT_INVENTORY,
    REJECTED_INVALID_PRODUCT,
    REJECTED_FAILED_ATTEMPTS
}
