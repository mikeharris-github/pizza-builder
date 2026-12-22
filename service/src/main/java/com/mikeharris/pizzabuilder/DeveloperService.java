package com.mikeharris.pizzabuilder;

import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

// SERVICE LAYER: signs up a developer and makes their sandbox key.
// Signing up twice with the same email gives you a second key.
@Service
public class DeveloperService {

    static final String SANDBOX_PREFIX = "pb_test_";

    private final ApiKeyStore apiKeys;
    private final SecureRandom random = new SecureRandom();

    public DeveloperService(ApiKeyStore apiKeys) {
        this.apiKeys = apiKeys;
    }

    public Developer signUp(DeveloperRequest request) {
        if (request.email() == null || request.email().isBlank()) {
            throw badEmail("missing_email", "We need an email to create your key.",
                    "Add an email, like dev@example.com.");
        }
        String email = request.email().trim();
        // A simple check: something, an @, then something with a dot in it.
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw badEmail("invalid_email", "That doesn't look like an email address.",
                    "Use the format name@example.com.");
        }

        String key = newSandboxKey();
        apiKeys.add(key, email);
        return new Developer(email, key);
    }

    // 24 random bytes written as text: far too many possibilities to guess.
    private String newSandboxKey() {
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        return SANDBOX_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private ApiException badEmail(String code, String message, String fix) {
        return new ApiException(HttpStatus.BAD_REQUEST, new ApiError(code, message, "email", fix));
    }
}
