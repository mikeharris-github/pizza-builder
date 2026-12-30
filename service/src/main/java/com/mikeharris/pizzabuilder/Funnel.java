package com.mikeharris.pizzabuilder;

import java.util.List;

// What GET /funnel sends to the funnel page. Totals only: no emails.
// The median is empty (null) until someone has made a first call.
public record Funnel(int signedUp, int firstCall, int firstQuote, int firstOrder,
        Double medianSecondsToFirstCall, CallSources callSources, List<OrderErrorCount> orderErrors) {}
