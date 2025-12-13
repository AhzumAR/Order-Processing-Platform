package com.zaeemrashid.order_service.consumer;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.zaeemrashid.order_service.constants.KafkaConstants;
import com.zaeemrashid.order_service.event.OrderCreatedEvent;

/**
 * Consumes order-created events published to Kafka.
 * Currently logs the received event payload.
 */
@Component
public class OrderEventConsumer {

    /**
     * Handles OrderCreatedEvent messages from the order-created topic.
     * 
     * @param oEvent event payload containing order creation details
     */
    @KafkaListener(topics = KafkaConstants.ORDER_CREATED, groupId = KafkaConstants.ORDER_CREATED_GROUP)
    public void handleOrderCreated(OrderCreatedEvent oEvent) {
        System.out.println(oEvent.toString());
    }

}
