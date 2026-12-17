package com.mikeharris.pizzabuilder;

import java.math.BigDecimal;
import java.util.List;

// A built pizza, sent back to the developer. Matches the Pizza schema in openapi.yaml.
public record Pizza(String id, String name, String size, String crust,
                    List<String> toppings, BigDecimal price) {}
