package com.mikeharris.pizzabuilder;

import java.util.List;

// What GET /my-keys sends to the dashboard: who is signed in, their keys,
// and where they stand with verification.
public record Dashboard(String email, List<KeySummary> keys, Verification verification) {}
