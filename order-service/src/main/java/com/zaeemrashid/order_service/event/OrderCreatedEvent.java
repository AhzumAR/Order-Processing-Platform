package com.zaeemrashid.order_service.event;

import java.time.Instant;
import java.util.UUID;

public record OrderCreatedEvent(UUID orderId, String productId, int quantity, Instant occurredAt) {

    public OrderCreatedEvent(UUID orderId, String productId, int quantity){
        this(orderId, productId, quantity, Instant.now());
    }

}
