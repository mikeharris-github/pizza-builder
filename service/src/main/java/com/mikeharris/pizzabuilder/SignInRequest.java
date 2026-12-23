package com.mikeharris.pizzabuilder;

// What the sign-in page sends to POST /sign-in-links: {"email": "dev@example.com"}
public record SignInRequest(String email) {}
