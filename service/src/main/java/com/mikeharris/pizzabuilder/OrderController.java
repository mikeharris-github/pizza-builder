package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER LAYER: code behind POST /orders. Hands the real work to OrderService.
@RestController
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // POST /orders -> orders the pizza in a quote and returns the order with 201 Created.
    @PostMapping("/orders")
    public ResponseEntity<Order> createOrder(@RequestBody OrderRequest request) {
        Order order = orderService.place(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }
}
