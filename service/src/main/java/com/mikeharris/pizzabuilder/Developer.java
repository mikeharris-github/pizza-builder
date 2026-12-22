package com.mikeharris.pizzabuilder;

// What POST /developers sends back: the email and the new sandbox key.
public record Developer(String email, String apiKey) {}
