package com.zaeemrashid.order_service.constants;

/**
 * Centralized Kafka names used by producers and consumers in this service.
 * Keeping these values in one place.
 */
public final class KafkaConstants {

    private KafkaConstants() {
    }

    public static final String ORDER_CREATED = "order-created";
    public static final String ORDER_CREATED_GROUP = "order-service-group";
}
