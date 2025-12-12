package com.zaeemrashid.order_service.consumer;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.zaeemrashid.order_service.constants.KafkaConstants;
import com.zaeemrashid.order_service.event.OrderCreatedEvent;

@Component
public class OrderEventConsumer {

    @KafkaListener(topics = KafkaConstants.ORDER_CREATED, groupId = KafkaConstants.ORDER_CREATED_GROUP)
    public void handleOrderCreated(OrderCreatedEvent oEvent){
        System.out.println(oEvent.toString());
    }

}
