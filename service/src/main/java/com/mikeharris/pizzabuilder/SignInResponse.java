package com.mikeharris.pizzabuilder;

// What POST /sign-in-links sends back. It never includes the link itself:
// the link only goes to the email's owner (for now, to Terminal).
public record SignInResponse(String message) {}
