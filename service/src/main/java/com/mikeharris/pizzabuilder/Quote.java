package com.mikeharris.pizzabuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

// A priced pizza that hasn't been ordered yet. Matches the Quote schema in openapi.yaml.
// expiresAt is when the quote stops being valid (15 minutes after it was made).
public record Quote(String id, String name, String size, String crust,
                    List<String> toppings, BigDecimal price, Instant expiresAt) {}
