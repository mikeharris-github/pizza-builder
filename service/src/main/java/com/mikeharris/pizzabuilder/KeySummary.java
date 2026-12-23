package com.mikeharris.pizzabuilder;

import java.time.LocalDateTime;

// One key in the dashboard's list. Never the whole key: we don't have it.
// environment is "sandbox" or "production".
// lastFour is empty (null) for keys made before we started saving it.
public record KeySummary(String environment, String lastFour, LocalDateTime createdAt) {}
