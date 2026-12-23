package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpStatus;

// Checks that an email looks right. Sign-up and sign-in both use it, so the rule lives in one place.
final class EmailCheck {

    private EmailCheck() {}

    // Returns the email without extra spaces, or stops the request with a 400 error.
    static String clean(String email, String messageIfMissing) {
        if (email == null || email.isBlank()) {
            throw badEmail("missing_email", messageIfMissing, "Add an email, like dev@example.com.");
        }
        String cleaned = email.trim();
        // A simple check: something, an @, then something with a dot in it.
        if (!cleaned.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw badEmail("invalid_email", "That doesn't look like an email address.",
                    "Use the format name@example.com.");
        }
        return cleaned;
    }

    private static ApiException badEmail(String code, String message, String fix) {
        return new ApiException(HttpStatus.BAD_REQUEST, new ApiError(code, message, "email", fix));
    }
}
