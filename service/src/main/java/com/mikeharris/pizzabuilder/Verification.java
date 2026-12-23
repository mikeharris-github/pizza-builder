package com.mikeharris.pizzabuilder;

import java.util.List;

// Where someone stands: "not_started", "approved", "needs_info" or "rejected",
// and how many more tries they have if we need something from them.
// needs says which numbers to fix: "taxId" (the business), "idNumber" (the person), or both.
public record Verification(String status, int triesLeft, String accountType, List<String> needs) {}
