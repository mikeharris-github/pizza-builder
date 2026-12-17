package com.mikeharris.pizzabuilder;

import java.util.List;

// What a developer sends to POST /pizzas. Matches the PizzaRequest schema in openapi.yaml.
// Spring turns the incoming JSON body into this record automatically.
public record PizzaRequest(String size, String crust, List<String> toppings) {}
