package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER LAYER (the server taking the order): code behind POST /pizzas and GET /pizzas/{id}.
// It only handles the web part and hands the real work to PizzaService.
@RestController
public class PizzaController {

    private final PizzaService pizzaService;

    public PizzaController(PizzaService pizzaService) {
        this.pizzaService = pizzaService;
    }

    // POST /pizzas -> builds a pizza and returns it with status 201 Created.
    // @RequestBody turns the JSON the developer sent into a PizzaRequest.
    @PostMapping("/pizzas")
    public ResponseEntity<Pizza> createPizza(@RequestBody PizzaRequest request) {
        Pizza pizza = pizzaService.build(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(pizza);
    }

    // GET /pizzas/{id} -> returns a pizza built earlier.
    // @PathVariable takes the {id} part of the URL, e.g. pz_8f3k2m.
    @GetMapping("/pizzas/{id}")
    public Pizza getPizza(@PathVariable String id) {
        return pizzaService.findById(id);
    }
}
