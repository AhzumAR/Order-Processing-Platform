package com.zaeemrashid.order_service.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Event payload published when a new order is created.
 * Used by downstream consumers to process order creation asynchronously.
 */
public record OrderCreatedEvent(UUID orderId, String productId, int quantity, Instant occurredAt) {

    /**
     * Creates a new OrderCreatedEvent using the current timestamp as occurredAt.
     */
    public OrderCreatedEvent(UUID orderId, String productId, int quantity) {
        this(orderId, productId, quantity, Instant.now());
    }

}
