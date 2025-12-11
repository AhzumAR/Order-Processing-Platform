package com.zaeemrashid.order_service.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.zaeemrashid.order_service.dto.CreateOrderRequest;
import com.zaeemrashid.order_service.model.Order;

@Service
public class OrderService {
    private Map<UUID, Order> orders = new ConcurrentHashMap<>();

    public Order createOrder(CreateOrderRequest request){

        Order currOrder = new Order(request.getProductId(), request.getQuantity());
        orders.put(currOrder.getId(), currOrder);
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
