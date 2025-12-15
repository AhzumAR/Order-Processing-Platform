package com.zaeemrashid.order_service.producer;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.zaeemrashid.order_service.constants.KafkaConstants;
import com.zaeemrashid.order_service.event.OrderCreatedEvent;

/**
 * Publishes order domain events to Kafka topics.
 * Used by the order business logic to publish order-created events.
 */
@Component
public class OrderEventProducer {

    private final KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate;

    public OrderEventProducer(KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    /**
     * Publishes an OrderCreatedEvent to the order-created Kafka topic.
     * Uses orderId as the Kafka key so all events for the same order are
     * sent to one partition and consumed in order.
     * 
     * @param orderEvent event payload containing order creation details
     */
    public void sendOrderCreatedEvent(OrderCreatedEvent orderEvent) {
        String key = orderEvent.orderId() != null ? orderEvent.orderId().toString() : "";
        kafkaTemplate.send(KafkaConstants.ORDER_CREATED, key, orderEvent);
    }
}
