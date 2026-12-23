package com.mikeharris.pizzabuilder;

// What the production key form sends to POST /verifications. All of it should be made up.
// accountType is "individual" or "business". The business answers are empty for individuals.
// name, birthDate, address and idNumber are about one person: you, or the business's owner.
// None of these answers are saved: we use them to decide, then let them go.
public record VerificationRequest(
        String accountType,
        String businessName, String businessAddress, String taxId, String role,
        String name, String birthDate, String address, String idNumber) {}
