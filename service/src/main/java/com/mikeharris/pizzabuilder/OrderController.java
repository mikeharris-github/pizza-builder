package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER LAYER: code behind POST /orders and GET /orders/{id}. Hands the real work to OrderService.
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

    // GET /orders/{id} -> returns an order placed earlier, e.g. ord_4h7p1x.
    @GetMapping("/orders/{id}")
    public Order getOrder(@PathVariable String id) {
        return orderService.findById(id);
    }
}
