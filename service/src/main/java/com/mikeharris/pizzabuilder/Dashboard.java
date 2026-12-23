package com.mikeharris.pizzabuilder;

import java.util.List;

// What GET /my-keys sends to the dashboard: who is signed in, and their keys.
public record Dashboard(String email, List<KeySummary> keys) {}
