package com.mikeharris.pizzabuilder;

import java.math.BigDecimal;

// One crust. Matches the Crust schema in openapi.yaml.
public record Crust(String id, String name, BigDecimal extraPrice) {}
