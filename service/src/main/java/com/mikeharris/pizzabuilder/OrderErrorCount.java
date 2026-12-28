package com.mikeharris.pizzabuilder;

// One row of the failed orders table on the funnel page.
// attempts counts every failure. developers counts each person once.
// code is empty (null) when it isn't one of our own errors, so status is there too.
public record OrderErrorCount(String code, int status, int attempts, int developers) {}
