package com.mikeharris.pizzabuilder;

// What GET /loyalty/points sends back. Only the balance: the customer agrees to share their
// points, so nothing else about them (not even a name) belongs here.
public record PointsBalance(int points) {}
