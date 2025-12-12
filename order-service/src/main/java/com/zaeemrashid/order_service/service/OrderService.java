package com.zaeemrashid.order_service.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.zaeemrashid.order_service.dto.CreateOrderRequest;
import com.zaeemrashid.order_service.event.OrderCreatedEvent;
import com.zaeemrashid.order_service.model.Order;
import com.zaeemrashid.order_service.producer.OrderEventProducer;

@Service
public class OrderService {
    private Map<UUID, Order> orders = new ConcurrentHashMap<>();
    private final OrderEventProducer orderProducer;

    public OrderService(OrderEventProducer oProducer) {
        this.orderProducer = oProducer;
    }

    public Order createOrder(CreateOrderRequest request){

        Order currOrder = new Order(request.getProductId(), request.getQuantity());
        orders.put(currOrder.getId(), currOrder);
        OrderCreatedEvent orderCreatedEvent = new OrderCreatedEvent(
                                                    currOrder.getId(), 
                                                    currOrder.getProductId(), 
                                                    currOrder.getQuantity()
                                                );
        orderProducer.sendOrderCreatedEvent(orderCreatedEvent);
        return currOrder;
    }

    public Optional<Order> getOrder(UUID orderId){
        return Optional.ofNullable(orders.get(orderId));
    }

    public List<Order> getAllOrders() {
        List<Order> orderList = new ArrayList<>(orders.values());
        return orderList;
    }
}
