package com.mikeharris.pizzabuilder;

// What a developer sends to POST /developers: {"email": "dev@example.com"}
public record DeveloperRequest(String email) {}
