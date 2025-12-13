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

/**
 * Handles business operations for orders.
 * Stores orders in an in-memory map and publishes order-created events.
 */
@Service
public class OrderService {
    private Map<UUID, Order> orders = new ConcurrentHashMap<>();
    private final OrderEventProducer orderProducer;

    public OrderService(OrderEventProducer oProducer) {
        this.orderProducer = oProducer;
    }

    /**
     * Creates an new Order {@link Order} from the incoming request, stores it in
     * memory,
     * and publishes and OrderCreatedEvent {@link OrderCreatedEvent} for downstream
     * consumers.
     * 
     * @param request payload containing order details used to create an order
     *                {@link CreateOrderRequest}
     * @return newly created Order that was stored and published as an event.
     */
    public Order createOrder(CreateOrderRequest request) {

        Order currOrder = new Order(request.getProductId(), request.getQuantity());
        orders.put(currOrder.getId(), currOrder);
        OrderCreatedEvent orderCreatedEvent = new OrderCreatedEvent(
                currOrder.getId(),
                currOrder.getProductId(),
                currOrder.getQuantity());
        orderProducer.sendOrderCreatedEvent(orderCreatedEvent);
        return currOrder;
    }

    /**
     * Retrieves a single order by its unique ID.
     * 
     * @param orderId UUID of the order to retrieve.
     * @return Optional containing the ORder if found, otherwise an empty Optional
     */
    public Optional<Order> getOrder(UUID orderId) {
        return Optional.ofNullable(orders.get(orderId));
    }

    /**
     * Retrieves all the orders that is currently stored in memory.
     * 
     * @return List of all stored Order ojects
     */
    public List<Order> getAllOrders() {
        List<Order> orderList = new ArrayList<>(orders.values());
        return orderList;
    }
}
