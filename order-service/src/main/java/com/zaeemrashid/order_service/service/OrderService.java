package com.zaeemrashid.order_service.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.zaeemrashid.order_service.constants.CassandraConstants;
import com.zaeemrashid.order_service.dto.CreateOrderRequest;
import com.zaeemrashid.order_service.event.OrderCreatedEvent;
import com.zaeemrashid.order_service.model.Order;
import com.zaeemrashid.order_service.producer.OrderEventProducer;
import com.zaeemrashid.order_service.repository.OrderRepository;
import com.zaeemrashid.order_service.repository.projection.OrderSnapshot;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * Handles business operations for orders.
 * Stores orders in an in-memory map and publishes order-created events.
 */
@Service
public class OrderService {
    private Map<UUID, Order> orders = new ConcurrentHashMap<>();
    private final OrderEventProducer orderProducer;
    private final OrderRepository orderRepository;
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private final Counter ordersCreatedCounter;

    public OrderService(OrderEventProducer oProducer, OrderRepository oRepository, MeterRegistry meterRegistry) {
        this.orderProducer = oProducer;
        this.orderRepository = oRepository;
        this.ordersCreatedCounter = Counter.builder("orders_created_total")
                .description("Total number of successfully created orders")
                .register(meterRegistry);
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

        log.info("Request accepted for product={}", request.getProductId());
        Order currOrder = new Order(request.getProductId(), request.getQuantity());
        OrderCreatedEvent orderCreatedEvent = new OrderCreatedEvent(
                currOrder.getId(),
                currOrder.getProductId(),
                currOrder.getQuantity());

        boolean applied = orderRepository.insertOrder(currOrder.getId().toString(), orderCreatedEvent.occurredAt(),
                currOrder.getProductId(), currOrder.getQuantity(),
                CassandraConstants.CREATED);

        if (!applied) {
            log.warn("FAILED SAVE FOR ORDER={}", currOrder.getId());
            throw new IllegalStateException("Failed to persist order " + currOrder.getId());
        }
        log.info("SUCCESSFUL SAVE FOR ORDER={}", currOrder.getId());
        ordersCreatedCounter.increment();
        // temp during migration
        orders.put(currOrder.getId(), currOrder);
        orderProducer.sendOrderCreatedEvent(orderCreatedEvent);
        return currOrder;
    }

    /**
     * Retrieves a single order by its unique ID.
     * 
     * @param orderId UUID of the order to retrieve.
     * @return Optional containing the ORder if found, otherwise an empty Optional
     */
    @Deprecated(since = "Introduced persistent storage and no longer need to retieve from map")
    public Optional<Order> getOrder(UUID orderId) {
        return Optional.ofNullable(orders.get(orderId));
    }

    public Optional<OrderSnapshot> getOrder(String orderId) {
        Optional<OrderSnapshot> optOrder = orderRepository.getOrderById(orderId);
        return optOrder;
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
