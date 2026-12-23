package com.mikeharris.pizzabuilder;

// What the production key form sends to POST /verifications. All of it should be made up.
// None of these answers are saved: we use them to decide, then let them go.
public record VerificationRequest(String name, String birthDate, String address, String idNumber) {}
