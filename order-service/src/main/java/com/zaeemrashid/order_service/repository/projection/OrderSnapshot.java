package com.zaeemrashid.order_service.repository.projection;

import java.time.Instant;

public record OrderSnapshot(String orderId, Instant createdAt, String productId, int quantity, String status,
        Instant updatedAt) {

}
