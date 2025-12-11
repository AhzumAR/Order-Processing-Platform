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
import com.zaeemrashid.order_service.service.OrderService;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService){
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<Order> createOrder(@RequestBody CreateOrderRequest request){

        Order createdOrder = orderService.createOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdOrder);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Order> getOrder(@PathVariable("id") UUID orderId){
        Optional<Order> retrievedOrder = orderService.getOrder(orderId);

        if (retrievedOrder.isPresent()){return ResponseEntity.status(HttpStatus.OK).body(retrievedOrder.get());}
        else{return ResponseEntity.status(HttpStatus.NOT_FOUND).build();}
    }

    @GetMapping
    public ResponseEntity<List<Order>> getAllOrders(){
        List <Order> retrievedOrder = orderService.getAllOrders();
        return ResponseEntity.status(HttpStatus.OK).body(retrievedOrder);
    }

}

