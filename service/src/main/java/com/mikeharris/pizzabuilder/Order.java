package com.mikeharris.pizzabuilder;

import java.math.BigDecimal;
import java.time.Instant;

// A placed order, sent back to the developer. Matches the Order schema in openapi.yaml.
// status is always "placed" for now.
public record Order(String id, String quoteId, String name, BigDecimal price,
                    String status, Instant placedAt) {}
