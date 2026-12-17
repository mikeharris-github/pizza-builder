package com.mikeharris.pizzabuilder;

import java.math.BigDecimal;

// One pizza size. Matches the Size schema in openapi.yaml.
// BigDecimal is used for money so prices stay exact (9.00, not 8.9999).
public record Size(String id, String name, int diameterInches, BigDecimal basePrice) {}
