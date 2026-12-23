package com.mikeharris.pizzabuilder;

// Where someone stands: "not_started", "approved", "needs_info" or "rejected",
// and how many more tries they have if we need something from them.
public record Verification(String status, int triesLeft) {}
