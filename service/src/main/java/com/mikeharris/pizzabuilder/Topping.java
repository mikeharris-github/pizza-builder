package com.mikeharris.pizzabuilder;

import java.math.BigDecimal;

// One topping. Matches the Topping schema in openapi.yaml.
// category is one of: meat, veggie, cheese.
public record Topping(String id, String name, String category, BigDecimal price) {}
