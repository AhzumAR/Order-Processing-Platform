package com.zaeemrashid.order_service.controller;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.zaeemrashid.order_service.dto.CreateOrderRequest;
import com.zaeemrashid.order_service.model.Order;
import com.zaeemrashid.order_service.repository.projection.OrderSnapshot;
import com.zaeemrashid.order_service.service.OrderService;

/**
 * Exposes HTTP endpoints for creating and retrieving orders.
 * Assigns business logic to {@link OrderService}
 */
@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * Creates a new order from the provided request payload.
     * 
     * @param request payload that contains order details {@link CreateOrderRequest}
     * @return HTTP 201 with the order in the response body
     */
    @PostMapping
    public ResponseEntity<Order> createOrder(@RequestBody CreateOrderRequest request) {
        try {
            Order createdOrder = orderService.createOrder(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(createdOrder);
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
    }

    /**
     * Retrieves an specified order by its unique id.
     * 
     * @param orderId UUID from the request path
     * @return HTTP 200 OK with the order if the order was found, HTTP 404 if not
     *         found
     */
    @GetMapping("/{id}")
    public ResponseEntity<OrderSnapshot> getOrder(@PathVariable("id") UUID orderId) {
        Optional<OrderSnapshot> retrievedOrder = orderService.getOrder(orderId.toString());

        if (retrievedOrder.isPresent()) {
            return ResponseEntity.status(HttpStatus.OK).body(retrievedOrder.get());
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    /**
     * Retrieves all currently stored orders
     * 
     * @return HTTP 200 with a list of all the orders found
     */
    @GetMapping
    public ResponseEntity<List<Order>> getAllOrders() {
        List<Order> retrievedOrder = orderService.getAllOrders();
        return ResponseEntity.status(HttpStatus.OK).body(retrievedOrder);
    }

}
